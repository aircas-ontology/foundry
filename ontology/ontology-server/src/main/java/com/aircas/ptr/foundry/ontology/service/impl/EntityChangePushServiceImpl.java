package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.document.EntityRelation;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.TableFieldMapping;
import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.TableFieldMappingMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyPropertyMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.service.EntityChangePushService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class EntityChangePushServiceImpl implements EntityChangePushService {

    private static final String TOPIC_PREFIX = "ontology.push.";
    private static final String TOPIC_SUFFIX = ".entity";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final OntologyPropertyMapper propertyMapper;
    private final OntologyMetaMapper metaMapper;
    private final OntologySpaceMapper spaceMapper;
    private final TableFieldMappingMapper tableFieldMappingMapper;

    @Override
    public void publishProperties(String schema, String table, Map<String, Object> before,
                                  Map<String, Object> after, String op, Long timestamp) {
        Map<String, Object> current = "d".equals(op) ? before : after;
        if (current == null || !List.of("c", "u", "d").contains(op)) {
            return;
        }
        List<OntologyProperty> mappedProperties = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getDatasourceId, table)
                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
        if (mappedProperties.isEmpty()) {
            log.warn("数据订阅属性推送跳过：物理表没有启用的属性映射, table={}.{}, op={}", schema, table, op);
            return;
        }

        Map<String, List<OntologyProperty>> byOntology = new LinkedHashMap<>();
        for (OntologyProperty property : mappedProperties) {
            byOntology.computeIfAbsent(property.getOntologyUniqueIdentifier(), ignored -> new ArrayList<>()).add(property);
        }
        for (var entry : byOntology.entrySet()) {
            OntologyMeta meta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                    .eq(OntologyMeta::getUniqueIdentifier, entry.getKey())
                    .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
            if (meta == null) {
                log.warn("数据订阅属性推送跳过：对象不存在或未启用, ontology={}, table={}.{}",
                        entry.getKey(), schema, table);
                continue;
            }
            OntologySpace space = spaceMapper.selectById(meta.getOntologySpaceId());
            // 导入场景的物理 schema 可能与 spaceApi 不同；自动绑定未回填 datasourceSchema 时才按 spaceApi 兜底。
            boolean schemaMatches = entry.getValue().stream()
                    .anyMatch(property -> Objects.equals(property.getDatasourceSchema(), schema))
                    || space != null && Objects.equals(space.getApiName(), schema);
            if (space == null || StringUtils.isBlank(space.getApiName()) || !schemaMatches) {
                log.warn("数据订阅属性推送跳过：空间与数据湖 schema 不匹配, ontology={}, spaceApi={}, schema={}, table={}",
                        entry.getKey(), space == null ? null : space.getApiName(), schema, table);
                continue;
            }
            Object entityPrimaryKey = resolveEntityPrimaryKey(schema, table, current, entry.getKey());
            if (entityPrimaryKey == null) {
                log.warn("属性变更无法定位实体主键，跳过推送: table={}.{}, ontology={}", schema, table, entry.getKey());
                continue;
            }
            for (OntologyProperty property : entry.getValue()) {
                String column = property.getDatasourceColumnName();
                if (StringUtils.isBlank(column) || !isChanged(before, after, column, op)) {
                    continue;
                }
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("spaceId", space.getId());
                body.put("spaceApi", space.getApiName());
                body.put("ontologyUniqueIdentifier", meta.getUniqueIdentifier());
                body.put("objectApi", meta.getApiName());
                body.put("changeType", "PROPERTY");
                body.put("propertyApiName", property.getApiName());
                body.put("entityPrimaryKey", entityPrimaryKey);
                body.put("op", op);
                body.put("before", valueMap(property.getApiName(), before, column));
                body.put("after", valueMap(property.getApiName(), after, column));
                body.put("changedFields", List.of(property.getApiName()));
                body.put("ts", timestamp == null ? System.currentTimeMillis() : timestamp);

                Map<String, String> headers = commonHeaders(space, meta, "PROPERTY", op);
                headers.put("propertyApiName", property.getApiName());
                send(space.getApiName(), meta.getApiName() + "|" + entityPrimaryKey, headers, body);
            }
        }
    }

    @Override
    public void publishRelation(OntologyLinkGroup link, EntityRelation relation, String op) {
        if (link == null || relation == null || relation.getFrom() == null || relation.getTo() == null) {
            return;
        }
        OntologyMeta fromMeta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, link.getOntologyUniqueIdentifierFrom()));
        OntologySpace space = spaceMapper.selectById(link.getOntologySpaceId());
        if (fromMeta == null || space == null || StringUtils.isAnyBlank(fromMeta.getApiName(), space.getApiName())) {
            return;
        }
        Object fromPk = relation.getFrom().getPrimaryKey();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("spaceId", space.getId());
        body.put("spaceApi", space.getApiName());
        body.put("changeType", "RELATION");
        body.put("linkUniqueIdentifier", link.getUniqueIdentifier());
        body.put("linkName", link.getName());
        body.put("op", op);
        body.put("ontologyFrom", link.getOntologyUniqueIdentifierFrom());
        body.put("entityPrimaryKeyFrom", fromPk);
        body.put("ontologyTo", link.getOntologyUniqueIdentifierTo());
        body.put("entityPrimaryKeyTo", relation.getTo().getPrimaryKey());
        body.put("status", relation.getStatus());
        body.put("visibilityWindows", relation.getTimeWindows());
        body.put("ts", System.currentTimeMillis());

        Map<String, String> headers = commonHeaders(space, fromMeta, "RELATION", op);
        headers.put("linkUniqueIdentifier", link.getUniqueIdentifier());
        send(space.getApiName(), fromMeta.getApiName() + "|" + fromPk, headers, body);
    }

    private Object resolveEntityPrimaryKey(String schema, String table, Map<String, Object> row, String ontologyUid) {
        OntologyProperty primaryKey = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUid)
                        .eq(OntologyProperty::getIsPrimaryKey, 1)
                        .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()))
                .stream().findFirst().orElse(null);
        if (primaryKey == null) {
            return null;
        }
        if (Objects.equals(table, primaryKey.getDatasourceId())) {
            return row.get(primaryKey.getDatasourceColumnName());
        }
        TableFieldMapping mapping = tableFieldMappingMapper.selectByTargetTable(schema, table);
        return mapping == null ? null : row.get(mapping.getTargetColumnName());
    }

    private boolean isChanged(Map<String, Object> before, Map<String, Object> after, String column, String op) {
        if ("c".equals(op)) {
            return after != null && after.containsKey(column);
        }
        if ("d".equals(op)) {
            return before != null && before.containsKey(column);
        }
        return after != null && after.containsKey(column)
                && (before == null || !Objects.equals(before.get(column), after.get(column)));
    }

    private Map<String, Object> valueMap(String apiName, Map<String, Object> row, String column) {
        if (row == null || !row.containsKey(column)) {
            return null;
        }
        return Collections.singletonMap(apiName, row.get(column));
    }

    private Map<String, String> commonHeaders(OntologySpace space, OntologyMeta meta,
                                               String changeType, String op) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("spaceId", String.valueOf(space.getId()));
        headers.put("spaceApi", space.getApiName());
        headers.put("objectApi", meta.getApiName());
        headers.put("ontologyUniqueIdentifier", meta.getUniqueIdentifier());
        headers.put("changeType", changeType);
        headers.put("op", op);
        return headers;
    }

    private void send(String spaceApi, String key, Map<String, String> headers, Map<String, Object> body) {
        try {
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    TOPIC_PREFIX + spaceApi + TOPIC_SUFFIX, null, key, objectMapper.writeValueAsString(body));
            headers.forEach((name, value) -> {
                if (value != null) {
                    record.headers().add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
                }
            });
            kafkaTemplate.send(record).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("数据订阅 Kafka 推送失败: topic={}, key={}", record.topic(), key, error);
                } else {
                    log.info("数据订阅 Kafka 推送成功: topic={}, key={}, partition={}, offset={}",
                            record.topic(), key, result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        } catch (JsonProcessingException e) {
            log.error("数据订阅消息序列化失败: key={}", key, e);
        }
    }
}
