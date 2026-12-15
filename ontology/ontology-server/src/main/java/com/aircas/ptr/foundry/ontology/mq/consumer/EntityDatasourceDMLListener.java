package com.aircas.ptr.foundry.ontology.mq.consumer;

import com.aircas.ptr.foundry.common.util.JsonUtil;
import com.aircas.ptr.foundry.ontology.model.dto.cdc.DebeziumEnvelopeDTO;
import com.aircas.ptr.foundry.ontology.service.EntityInstanceCdcJobService;
import com.aircas.ptr.foundry.ontology.service.EntityChangePushService;
import com.alibaba.fastjson2.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.apache.commons.lang3.StringUtils;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 * 数据湖库（entity_datasource）DML CDC 消费者：
 * 将 Debezium 捕获的表行变更同步到 ES ontology_instance 索引。
 * <p>
 * 消息结构：before/after 为动态列 Map（列名 -> 值），schema/表名取自 source.schema / source.table；
 * 主表/从表判定与具体同步逻辑由 {@link EntityInstanceCdcJobService} 完成。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "foundry.integration.cdc", name = "enabled", havingValue = "true", matchIfMissing = true)
public class EntityDatasourceDMLListener {

    @Autowired
    EntityInstanceCdcJobService entityInstanceCdcJobService;

    @Autowired
    EntityChangePushService entityChangePushService;

    @KafkaListener(id = EntityDatasourceCdcTopics.LISTENER_ID,
            topicPattern = EntityDatasourceCdcTopics.TOPIC_PATTERN,
            groupId = "${cdc.consumer-group:cdc-monitor-group}")
    public void consumeAllTables(ConsumerRecord<String, String> record) {
        log.debug("数据湖 CDC message, topic={}, partition={}, offset={}, key={}, value={}",
                record.topic(), record.partition(), record.offset(), record.key(), record.value());

        DebeziumEnvelopeDTO<Map<String, Object>> envelope;
        try {
            envelope = JsonUtil.parseObject(record.value(), new TypeReference<>() {
            });
        } catch (Exception e) {
            log.error("数据湖CDC消息解析失败, topic={}", record.topic(), e);
            return;
        }
        // 心跳（__debezium-heartbeat）、schema history 等非 DML 消息无 op/source，直接忽略
        if (envelope == null || envelope.getOp() == null || envelope.getSource() == null) {
            return;
        }
        String schema = envelope.getSource().getSchema();
        String table = envelope.getSource().getTable();
        if (StringUtils.isEmpty(schema) || StringUtils.isEmpty(table)) {
            return;
        }
        String op = envelope.getOp();
        log.debug("数据湖 CDC, op={}, table=[{}.{}]", op, schema, table);
        // 对外数据订阅只依赖已经提交的数据库 CDC，不应被后续 ES、向量或图同步失败阻断。
        publishChange(schema, table, envelope, op);
        try {
            if (Objects.equals(op, "c") || Objects.equals(op, "r")) {
                // r = 连接器快照阶段读到的存量行，按创建处理
                entityInstanceCdcJobService.handleCreateCdc(schema, table, envelope.getAfter());
            } else if (Objects.equals(op, "u")) {
                // 注意：PG 默认 REPLICA IDENTITY 下 u 消息 before 为 null，服务层已兜底（按 after 主键 upsert）
                entityInstanceCdcJobService.handleUpdateCdc(schema, table, envelope.getBefore(), envelope.getAfter());
            } else if (Objects.equals(op, "d")) {
                entityInstanceCdcJobService.handleDeleteCdc(schema, table, envelope.getBefore());
            }
        } catch (Exception e) {
            log.error("数据湖CDC同步失败, op={}, table=[{}.{}], value={}", op, schema, table, record.value(), e);
        }
    }

    private void publishChange(String schema, String table,
                               DebeziumEnvelopeDTO<Map<String, Object>> envelope, String op) {
        try {
            if (Objects.equals(op, "c")) {
                entityChangePushService.publishProperties(
                        schema, table, null, envelope.getAfter(), op, envelope.getTsMs());
            } else if (Objects.equals(op, "u")) {
                entityChangePushService.publishProperties(
                        schema, table, envelope.getBefore(), envelope.getAfter(), op, envelope.getTsMs());
            } else if (Objects.equals(op, "d")) {
                entityChangePushService.publishProperties(
                        schema, table, envelope.getBefore(), null, op, envelope.getTsMs());
            }
        } catch (Exception e) {
            log.error("数据订阅属性推送处理失败, op={}, table=[{}.{}]", op, schema, table, e);
        }
    }
}
