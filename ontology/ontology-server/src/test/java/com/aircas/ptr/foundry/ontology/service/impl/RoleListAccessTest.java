package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRolePermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleListAccessTest {

    private final SysRoleMapper roleMapper = mock(SysRoleMapper.class);
    private final SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);
    private final AuthorizationService authorization = mock(AuthorizationService.class);
    private final RoleServiceImpl service = new RoleServiceImpl(roleMapper, permissionMapper,
            mock(SysRolePermissionMapper.class), mock(UserSpaceRoleMapper.class), authorization);

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), SysRole.class);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void spaceOwnerCanListOnlyAssignableRoles() {
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        when(permissionMapper.selectList(any())).thenReturn(List.of());
        when(roleMapper.selectList(any())).thenReturn(List.of());

        service.list("USER", "SPACE", "空间");

        ArgumentCaptor<LambdaQueryWrapper> query = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(roleMapper).selectList(query.capture());
        String sql = query.getValue().getSqlSegment().toLowerCase();
        assertTrue(sql.contains("role_code in"), sql);
        assertTrue(sql.contains("role_type ="), sql);
        assertTrue(sql.contains("role_code like"), sql);
        assertTrue(sql.contains("role_name like"), sql);
        var values = query.getValue().getParamNameValuePairs().values();
        assertTrue(values.contains("USER"));
        assertTrue(values.contains(AuthorizationService.ROLE_SPACE_VIEWER));
        assertTrue(values.contains(AuthorizationService.ROLE_SPACE_EDITOR));
        assertTrue(values.contains(AuthorizationService.ROLE_NO_PERMISSION));
        assertFalse(values.contains(AuthorizationService.ROLE_SPACE_ALL_READ));
        assertFalse(values.contains(AuthorizationService.ROLE_SPACE_ALL_WRITE));
    }

    @Test
    void spaceOwnerCannotRequestOpenApiRoleList() {
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));

        assertTrue(service.list("OPENAPI", null, null).isEmpty());
    }

    @Test
    void ordinaryUserCannotListRoles() {
        when(authorization.managedSpaceIds()).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.list(null, null, null));
    }
}
