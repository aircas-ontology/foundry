package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.DataLakeObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class EntityServiceImportBatchTest {

    @Test
    void importRelatedRowsShouldSplitBeforePostgresqlParameterLimit() {
        var dataLakeMapper = mock(DataLakeObjectMapper.class);
        var service = new EntityServiceImpl();
        ReflectionTestUtils.setField(service, "objectMapper", dataLakeMapper);

        int rowCount = 17_000;
        int columnCount = 4;
        var rows = rows(rowCount, columnCount);

        // 旧逻辑会把 17,000 * 4 = 68,000 个参数拼成一条 SQL，超过 PostgreSQL 的 65,535 上限。
        assertTrue((long) rowCount * columnCount > 65_535);

        ReflectionTestUtils.invokeMethod(service, "batchInsertObject", "test_schema", "detail_table", rows);

        // 当前每批最多 1,000 行，即每条 SQL 只有 4,000 个参数；17,000 行应拆成 17 批。
        verify(dataLakeMapper, times(17))
                .batchInsertObject(eq("test_schema"), eq("detail_table"), anyList());
    }

    @Test
    void wideRowsShouldCalculateBatchSizeFromColumnCount() {
        var service = new EntityServiceImpl();

        // 100 列时每批最多 floor(65,535 / 100) = 655 行。
        var batchSize = ReflectionTestUtils.<Integer>invokeMethod(service, "wildcardInsertBatchSize", 100);

        assertEquals(655, batchSize);
        assertTrue((long) batchSize * 100 <= 65_535);
        assertTrue((long) (batchSize + 1) * 100 > 65_535);
    }

    private List<Map<String, Object>> rows(int rowCount, int columnCount) {
        var rows = new ArrayList<Map<String, Object>>(rowCount);
        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            var row = new LinkedHashMap<String, Object>(columnCount);
            for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
                row.put("column_" + columnIndex, rowIndex + "_" + columnIndex);
            }
            rows.add(row);
        }
        return rows;
    }
}
