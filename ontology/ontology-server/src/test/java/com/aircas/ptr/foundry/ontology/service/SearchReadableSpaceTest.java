package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.po.SysPermission;
import com.aircas.ptr.foundry.ontology.model.po.SysRolePermission;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRolePermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchReadableSpaceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, UserSpaceRole.class);
        TableInfoHelper.initTableInfo(assistant, SysPermission.class);
        TableInfoHelper.initTableInfo(assistant, SysRolePermission.class);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void roleBindingAloneDoesNotGrantSearchAccess() {
        AuthorizationService service = mock(AuthorizationService.class, CALLS_REAL_METHODS);
        UserSpaceRoleMapper bindingMapper = mock(UserSpaceRoleMapper.class);
        SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);
        SysRolePermissionMapper rolePermissionMapper = mock(SysRolePermissionMapper.class);
        ReflectionTestUtils.setField(service, "userSpaceRoleMapper", bindingMapper);
        ReflectionTestUtils.setField(service, "sysPermissionMapper", permissionMapper);
        ReflectionTestUtils.setField(service, "sysRolePermissionMapper", rolePermissionMapper);
        doReturn(User.builder().id(7).build()).when(service).currentUser();
        doReturn(false).when(service).isAdmin(7);
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                UserSpaceRole.builder().userId(7).spaceId(10).roleId(11L).build(),
                UserSpaceRole.builder().userId(7).spaceId(20).roleId(12L).build()));
        when(permissionMapper.selectList(any())).thenReturn(List.of(
                SysPermission.builder().id(1L).permissionCode("OBJECT_READ").build()));
        when(rolePermissionMapper.selectList(any())).thenReturn(List.of(
                SysRolePermission.builder().roleId(11L).permissionId(1L).build()));

        assertEquals(List.of(10), service.readableSpaceIds(AuthorizationService.ResourceType.OBJECT));

        ArgumentCaptor<LambdaQueryWrapper> query = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(permissionMapper).selectList(query.capture());
        query.getValue().getSqlSegment();
        assertTrue(query.getValue().getParamNameValuePairs().containsValue("OBJECT_READ"));
        assertTrue(query.getValue().getParamNameValuePairs().containsValue("OBJECT_WRITE"));
    }
}
