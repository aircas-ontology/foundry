package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.po.DatasourceConnection;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.DatasourceConnectionMapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpaceAccessGuardDatasourceTest {

    private final DatasourceConnectionMapper mapper = mock(DatasourceConnectionMapper.class);
    private final SpaceAccessGuard guard = new SpaceAccessGuard(
            null, null, null, mapper, null, null, null, null, null, null);

    @Test
    void boundSpaceMayOnlyUseItsOwnDatasource() {
        when(mapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(mapper.selectById(1)).thenReturn(DatasourceConnection.builder().spaceId(12).build());
        when(mapper.selectById(2)).thenReturn(DatasourceConnection.builder().build());
        when(mapper.selectById(3)).thenReturn(DatasourceConnection.builder().spaceId(34).build());

        assertDoesNotThrow(() -> guard.requireAvailableDatasourceInSpace(1, 12));
        assertThrows(BusinessException.class, () -> guard.requireAvailableDatasourceInSpace(2, 12));
        assertThrows(BusinessException.class, () -> guard.requireAvailableDatasourceInSpace(3, 12));
    }

    @Test
    void unboundSpaceMayOnlyUsePublicDatasource() {
        when(mapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(mapper.selectById(2)).thenReturn(DatasourceConnection.builder().build());
        when(mapper.selectById(3)).thenReturn(DatasourceConnection.builder().spaceId(34).build());

        assertDoesNotThrow(() -> guard.requireAvailableDatasourceInSpace(2, 12));
        assertThrows(BusinessException.class, () -> guard.requireAvailableDatasourceInSpace(3, 12));
    }

    @Test
    void publicManagementRejectsBoundDatasource() {
        when(mapper.selectById(2)).thenReturn(DatasourceConnection.builder().build());
        when(mapper.selectById(3)).thenReturn(DatasourceConnection.builder().spaceId(34).build());

        assertDoesNotThrow(() -> guard.requirePublicDatasource(2));
        assertThrows(BusinessException.class, () -> guard.requirePublicDatasource(3));
    }
}
