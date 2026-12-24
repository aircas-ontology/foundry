package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.po.DatasourceConnection;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.DatasourceConnectionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class DatasourceConnectionServiceScopeTest {

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), DatasourceConnection.class);
    }

    private final DatasourceConnectionMapper mapper = mock(DatasourceConnectionMapper.class);
    private final DatasourceConnectionServiceImpl service = new DatasourceConnectionServiceImpl();

    DatasourceConnectionServiceScopeTest() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.selectList(any())).thenReturn(List.of());
    }

    @Test
    void boundSpaceDoesNotFallBackToPublicWhenKeywordMisses() {
        when(mapper.selectCount(any())).thenReturn(1L);

        service.searchAvailableBySpace(12, "missing");

        String sql = capturedSearchSql();
        assertTrue(sql.toLowerCase().contains("space_id ="), sql);
        assertFalse(sql.toLowerCase().contains("space_id is null"), sql);
    }

    @Test
    void unboundSpaceSearchesOnlyPublicDatasources() {
        when(mapper.selectCount(any())).thenReturn(0L);

        service.searchAvailableBySpace(12, null);

        String sql = capturedSearchSql();
        assertTrue(sql.toLowerCase().contains("space_id is null"), sql);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private String capturedSearchSql() {
        ArgumentCaptor<LambdaQueryWrapper> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mapper).selectList(captor.capture());
        return captor.getValue().getSqlSegment();
    }
}
