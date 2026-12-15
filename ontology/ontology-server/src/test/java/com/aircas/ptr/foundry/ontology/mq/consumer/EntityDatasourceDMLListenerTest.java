package com.aircas.ptr.foundry.ontology.mq.consumer;

import com.aircas.ptr.foundry.ontology.service.EntityChangePushService;
import com.aircas.ptr.foundry.ontology.service.EntityInstanceCdcJobService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EntityDatasourceDMLListenerTest {

    @Mock
    EntityInstanceCdcJobService cdcJobService;

    @Mock
    EntityChangePushService pushService;

    @InjectMocks
    EntityDatasourceDMLListener listener;

    @Test
    void shouldSyncButNotPushSnapshotRows() {
        listener.consumeAllTables(record("r", null, Map.of("id", 101), 1000L));

        verify(cdcJobService).handleCreateCdc("battlefield_a", "ship", Map.of("id", 101));
        verify(pushService, never()).publishProperties(any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldPushCreateUpdateAndDeleteEvents() {
        Map<String, Object> oldRow = Map.of("id", 101, "lon", 118.80);
        Map<String, Object> newRow = Map.of("id", 101, "lon", 118.85);

        listener.consumeAllTables(record("c", null, newRow, 1001L));
        listener.consumeAllTables(record("u", oldRow, newRow, 1002L));
        listener.consumeAllTables(record("d", oldRow, null, 1003L));

        verify(pushService).publishProperties(eq("battlefield_a"), eq("ship"), isNull(), anyMap(), eq("c"), eq(1001L));
        verify(pushService).publishProperties(eq("battlefield_a"), eq("ship"), anyMap(), anyMap(), eq("u"), eq(1002L));
        verify(pushService).publishProperties(eq("battlefield_a"), eq("ship"), anyMap(), isNull(), eq("d"), eq(1003L));
    }

    private ConsumerRecord<String, String> record(String op, Map<String, Object> before,
                                                   Map<String, Object> after, long timestamp) {
        String beforeJson = before == null ? "null" : jsonRow(before);
        String afterJson = after == null ? "null" : jsonRow(after);
        String value = "{\"before\":" + beforeJson
                + ",\"after\":" + afterJson
                + ",\"source\":{\"schema\":\"battlefield_a\",\"table\":\"ship\"}"
                + ",\"op\":\"" + op + "\",\"ts_ms\":" + timestamp + "}";
        return new ConsumerRecord<>("entity_datasource_server.battlefield_a.ship", 0, 0L, "101", value);
    }

    private String jsonRow(Map<String, Object> row) {
        return row.entrySet().stream()
                .map(entry -> "\"" + entry.getKey() + "\":" + entry.getValue())
                .collect(java.util.stream.Collectors.joining(",", "{", "}"));
    }
}
