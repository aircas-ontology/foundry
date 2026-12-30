package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.document.EntityRelation;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.vo.SpacePushTopicBackfillVO;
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
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class EntityChangePushServiceImpl implements EntityChangePushService {

    private static final String TOPIC_PREFIX = "ontology.push.";
    private static final String TOPIC_SUFFIX = ".entity";
    private static final String CHILD_ROW_PRIMARY_KEY_COLUMN = "id";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final KafkaProperties kafkaProperties;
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
            Object dataPrimaryKey = resolveDataPrimaryKey(schema, table, current, entityPrimaryKey);
            if (dataPrimaryKey == null) {
                log.warn("属性变更无法定位数据行主键，跳过推送: table={}.{}, ontology={}", schema, table, entry.getKey());
                continue;
            }
            List<Map<String, Object>> beforeProperties = propertyValues(entry.getValue(), before, op);
            List<Map<String, Object>> afterProperties = propertyValues(entry.getValue(), after, op);
            if (beforeProperties.isEmpty() && afterProperties.isEmpty()) {
                continue;
            }
            Map<String, Object> body = new LinkedHashMap<>();
                body.put("spaceId", space.getId());
                body.put("spaceApi", space.getApiName());
                body.put("spaceDisplayName", space.getDisplayName());
                body.put("ontologyUniqueIdentifier", meta.getUniqueIdentifier());
                body.put("objectApi", meta.getApiName());
                body.put("objectDisplayName", meta.getDisplayName());
                body.put("changeType", "PROPERTY");
                body.put("entityPrimaryKey", entityPrimaryKey);
                body.put("dataPrimaryKey", dataPrimaryKey);
                body.put("op", externalOp(op));
                body.put("before", beforeProperties.isEmpty() ? null : beforeProperties);
                body.put("after", afterProperties.isEmpty() ? null : afterProperties);
                body.put("ts", timestamp == null ? System.currentTimeMillis() : timestamp);

            Map<String, String> headers = commonHeaders(space, meta, "PROPERTY", externalOp(op));
            send(space.getApiName(), meta.getApiName() + "|" + entityPrimaryKey, headers, body);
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
        body.put("spaceDisplayName", space.getDisplayName());
        body.put("changeType", "RELATION");
        body.put("linkUniqueIdentifier", link.getUniqueIdentifier());
        body.put("linkName", link.getName());
        body.put("op", externalOp(op));
        body.put("ontologyFrom", link.getOntologyUniqueIdentifierFrom());
        body.put("ontologyFromDisplayName", fromMeta.getDisplayName());
        body.put("entityPrimaryKeyFrom", fromPk);
        body.put("entityPrimaryKeyFromDisplayName", relation.getFrom().getDisplayName());
        body.put("ontologyTo", link.getOntologyUniqueIdentifierTo());
        OntologyMeta toMeta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, link.getOntologyUniqueIdentifierTo()));
        body.put("ontologyToDisplayName", toMeta == null ? null : toMeta.getDisplayName());
        body.put("entityPrimaryKeyTo", relation.getTo().getPrimaryKey());
        body.put("entityPrimaryKeyToDisplayName", relation.getTo().getDisplayName());
        if (!"delete".equals(externalOp(op))) {
            body.put("status", relation.getStatus());
            body.put("visibilityWindows", relation.getTimeWindows());
        }
        body.put("ts", System.currentTimeMillis());

        Map<String, String> headers = commonHeaders(space, fromMeta, "RELATION", externalOp(op));
        headers.put("linkUniqueIdentifier", link.getUniqueIdentifier());
        send(space.getApiName(), fromMeta.getApiName() + "|" + fromPk, headers, body);
    }

    @Override
    public void createSpaceTopic(String spaceApi) {
        if (StringUtils.isBlank(spaceApi)) {
            return;
        }
        String topic = TOPIC_PREFIX + spaceApi + TOPIC_SUFFIX;
        try {
            var properties = kafkaProperties.buildAdminProperties();
            properties.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 10000);
            try (AdminClient adminClient = AdminClient.create(properties)) {
                var newTopic = new NewTopic(topic, Optional.empty(), Optional.empty());
                adminClient.createTopics(List.of(newTopic)).all().get(10, TimeUnit.SECONDS);
                log.info("空间数据推送 topic 已创建，topic={}", topic);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("创建空间数据推送 topic 被中断，topic={}", topic, e);
        } catch (ExecutionException e) {
            if (!(e.getCause() instanceof TopicExistsException)) {
                log.warn("创建空间数据推送 topic 失败，topic={}", topic, e);
            }
        } catch (Exception e) {
            log.warn("创建空间数据推送 topic 失败，topic={}", topic, e);
        }
    }

    @Override
    public SpacePushTopicBackfillVO backfillSpaceTopics(List<String> spaceApis) {
        var topics = spaceApis.stream().filter(StringUtils::isNotBlank)
                .map(api -> TOPIC_PREFIX + api + TOPIC_SUFFIX).distinct().sorted().toList();
        var created = new ArrayList<String>();
        var existing = new ArrayList<String>();
        var failed = new LinkedHashMap<String, String>();
        if (topics.isEmpty()) {
            return new SpacePushTopicBackfillVO(created, existing, failed);
        }

        try {
            var properties = kafkaProperties.buildAdminProperties();
            properties.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 10000);
            try (AdminClient adminClient = AdminClient.create(properties)) {
                var knownTopics = adminClient.listTopics().names().get(10, TimeUnit.SECONDS);
                var missing = new ArrayList<NewTopic>();
                for (var topic : topics) {
                    if (knownTopics.contains(topic)) {
                        existing.add(topic);
                    } else {
                        missing.add(new NewTopic(topic, Optional.empty(), Optional.empty()));
                    }
                }
                if (!missing.isEmpty()) {
                    var results = adminClient.createTopics(missing).values();
                    for (var topic : missing) {
                        try {
                            results.get(topic.name()).get();
                            created.add(topic.name());
                        } catch (ExecutionException e) {
                            if (e.getCause() instanceof TopicExistsException) {
                                existing.add(topic.name());
                            } else {
                                failed.put(topic.name(), e.getCause().getMessage());
                                log.warn("补建空间数据推送 topic 失败，topic={}", topic.name(), e);
                            }
                        }
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("补建 Kafka Topic 操作被中断", HttpStatus.SERVICE_UNAVAILABLE);
        } catch (Exception e) {
            log.warn("无法补建空间数据推送 topic", e);
            throw new BusinessException("无法查询或创建 Kafka Topic，请查看服务日志", HttpStatus.SERVICE_UNAVAILABLE);
        }
        return new SpacePushTopicBackfillVO(created, existing, failed);
    }

    @Override
    public void deleteSpaceTopic(String spaceApi) {
        if (StringUtils.isBlank(spaceApi)) {
            return;
        }
        List<String> bootstrapServers = kafkaProperties.getBootstrapServers();
        if (bootstrapServers == null || bootstrapServers.isEmpty()) {
            log.warn("未配置 Kafka 地址，无法删除空间数据推送 topic，spaceApi={}", spaceApi);
            return;
        }
        String topic = TOPIC_PREFIX + spaceApi + TOPIC_SUFFIX;
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", bootstrapServers));
        properties.put(AdminClientConfig.CLIENT_ID_CONFIG, "ontology-space-topic-cleaner");
        try (AdminClient adminClient = AdminClient.create(properties)) {
            if (!adminClient.listTopics().names().get(10, TimeUnit.SECONDS).contains(topic)) {
                return;
            }
            adminClient.deleteTopics(List.of(topic)).all().get(10, TimeUnit.SECONDS);
            log.info("空间数据推送 topic 已删除，spaceApi={}, topic={}", spaceApi, topic);
        } catch (Exception e) {
            log.warn("删除空间数据推送 topic 失败，spaceApi={}, topic={}", spaceApi, topic, e);
        }
    }

    private List<Map<String, Object>> propertyValues(List<OntologyProperty> properties,
                                                      Map<String, Object> row, String op) {
        if (row == null) {
            return List.of();
        }
        List<Map<String, Object>> values = new ArrayList<>();
        for (OntologyProperty property : properties) {
            String column = property.getDatasourceColumnName();
            if (StringUtils.isBlank(column) || !row.containsKey(column)) {
                continue;
            }
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("propertyApiName", property.getApiName());
            value.put("propertyDisplayName", property.getDisplayName());
            value.put("propertyValue", row.get(column));
            values.add(value);
        }
        return values;
    }

    /**
     * 主表的行主键就是实体主键；扩展分组表统一使用物理列 {@code id} 作为行主键。
     */
    private Object resolveDataPrimaryKey(String schema, String table, Map<String, Object> row,
                                         Object entityPrimaryKey) {
        // table_field_mapping 只记录扩展表；主表没有映射，行主键沿用实体主键。
        if (tableFieldMappingMapper.selectByTargetTable(schema, table) == null) {
            return entityPrimaryKey;
        }
        return row == null ? null : row.get(CHILD_ROW_PRIMARY_KEY_COLUMN);
    }

    private String externalOp(String op) {
        return switch (op) {
            case "c" -> "create";
            case "u" -> "update";
            case "d" -> "delete";
            default -> op;
        };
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
