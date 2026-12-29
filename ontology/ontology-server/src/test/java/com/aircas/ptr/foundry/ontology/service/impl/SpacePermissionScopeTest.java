package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.param.SpacePermissionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpacePermissionScopeTest {

    private final UserSpaceRoleMapper bindingMapper = mock(UserSpaceRoleMapper.class);
    private final OntologySpaceMapper spaceMapper = mock(OntologySpaceMapper.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final SysRoleMapper roleMapper = mock(SysRoleMapper.class);
    private final AuthorizationService authorization = mock(AuthorizationService.class);
    private final SpacePermissionServiceImpl service = new SpacePermissionServiceImpl(bindingMapper,
            spaceMapper, userMapper, roleMapper, mock(SysPermissionMapper.class), authorization);

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, UserSpaceRole.class);
        TableInfoHelper.initTableInfo(assistant, OntologySpace.class);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void managedSpaceSearchFiltersSpacesWithinOwnerScope() {
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        when(spaceMapper.selectList(any())).thenReturn(List.of());

        service.listManagedSpaces(12, "舰", "Ship", 0);

        ArgumentCaptor<LambdaQueryWrapper> query = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(spaceMapper).selectList(query.capture());
        String sql = query.getValue().getSqlSegment().toLowerCase();
        assertTrue(sql.contains("id in"), sql);
        assertTrue(sql.contains("display_name like"), sql);
        assertTrue(sql.contains("api_name like"), sql);
        assertTrue(sql.contains("type ="), sql);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void spaceUserListQueriesOnlyBoundMembersAndAppliesFieldFilters() {
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                UserSpaceRole.builder().userId(3).spaceId(12).roleId(11L).build()));
        when(userMapper.selectList(any())).thenReturn(List.of(User.builder().id(3).username("member").build()));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(
                SysRole.builder().id(11L).roleCode(AuthorizationService.ROLE_SPACE_VIEWER).build()));
        when(authorization.permissionCodesForRole(any())).thenReturn(Set.of());

        assertEquals(1, service.listSpaceUsers(12, "mem", "SYSTEM_USER", "VIEWER").size());
        assertTrue(service.listSpaceUsers(12, "mem", "SYSTEM_USER", "EDITOR").isEmpty());

        ArgumentCaptor<LambdaQueryWrapper> query = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(userMapper, org.mockito.Mockito.atLeastOnce()).selectList(query.capture());
        String sql = query.getValue().getSqlSegment().toLowerCase();
        assertTrue(sql.contains("id in"), sql);
        assertTrue(sql.contains("username like"), sql);
        assertTrue(sql.contains("user_type ="), sql);
    }

    @Test
    void spaceUserListIncludesPlatformAdminGlobalBinding() {
        UserSpaceRole spaceBinding = UserSpaceRole.builder().userId(3).spaceId(12).roleId(11L).build();
        UserSpaceRole platformBinding = UserSpaceRole.builder().userId(1).spaceId(null).roleId(10L).build();
        when(bindingMapper.selectList(any())).thenReturn(List.of(spaceBinding), List.of(platformBinding));
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(10L)
                .roleCode(AuthorizationService.ROLE_PLATFORM_ADMIN).roleType("USER").build());
        when(userMapper.selectList(any())).thenReturn(List.of(
                User.builder().id(1).username("admin").userType("SYSTEM_USER").build(),
                User.builder().id(3).username("member").userType("SYSTEM_USER").build()));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(
                SysRole.builder().id(10L).roleCode(AuthorizationService.ROLE_PLATFORM_ADMIN).roleType("USER").build(),
                SysRole.builder().id(11L).roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build()));
        when(authorization.permissionCodesForRole(any())).thenReturn(Set.of());

        List<com.aircas.ptr.foundry.ontology.model.vo.SpacePermissionVO> users =
                service.listSpaceUsers(12, null, null, null);

        assertEquals(2, users.size());
        assertEquals(AuthorizationService.ROLE_PLATFORM_ADMIN, users.get(0).getRoleCode());
        assertEquals(AuthorizationService.ROLE_SPACE_VIEWER, users.get(1).getRoleCode());
    }

    @Test
    void ownerCannotSeeOrChangeOpenApiUserThroughSpacePermissions() {
        User apiUser = User.builder().id(9).username("api-user").userType("OPENAPI_USER").build();
        UserSpaceRole binding = UserSpaceRole.builder().id(19L).userId(9).spaceId(12).roleId(13L).build();
        when(bindingMapper.selectList(any())).thenReturn(List.of(binding));
        when(userMapper.selectList(any())).thenReturn(List.of(apiUser));
        when(userMapper.selectById(9)).thenReturn(apiUser);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(SysRole.builder().id(13L)
                .roleCode(AuthorizationService.ROLE_SPACE_ALL_READ).roleType("OPENAPI").build()));

        assertTrue(service.listSpaceUsers(12, null, null, null).isEmpty());
        assertTrue(service.listSpaceUsers(12, null, "OPENAPI_USER", null).isEmpty());
        assertThrows(BusinessException.class, () -> service.getPermission(12, 9));
        SpacePermissionUpdateParam update = new SpacePermissionUpdateParam();
        update.setRoleCode(AuthorizationService.ROLE_SPACE_ALL_WRITE);
        assertThrows(BusinessException.class, () -> service.updatePermission(12, 9, update));
        assertThrows(BusinessException.class, () -> service.deletePermission(12, 9));
        verify(bindingMapper, never()).updateById(any(UserSpaceRole.class));
        verify(bindingMapper, never()).deleteById(19L);

        when(authorization.isAdmin()).thenReturn(true);
        when(bindingMapper.selectOne(any())).thenReturn(binding);
        when(roleMapper.selectById(13L)).thenReturn(SysRole.builder().id(13L)
                .roleCode(AuthorizationService.ROLE_SPACE_ALL_READ).build());
        when(authorization.permissionCodesForRole(13L)).thenReturn(Set.of());
        assertEquals(1, service.listSpaceUsers(12, null, null, null).size());
        assertEquals(9, service.getPermission(12, 9).getUserId());
    }

    @Test
    void ownerCannotChangeAnotherOwnerRole() {
        when(authorization.currentUser()).thenReturn(User.builder().id(1).username("owner1").build());
        when(userMapper.selectById(2)).thenReturn(User.builder().id(2).username("owner2").build());
        when(bindingMapper.selectOne(any())).thenReturn(
                UserSpaceRole.builder().id(7L).userId(2).spaceId(12).roleId(10L).build());
        when(roleMapper.selectOne(any())).thenReturn(
                SysRole.builder().id(10L).roleCode(AuthorizationService.ROLE_SPACE_ADMIN).build());
        when(bindingMapper.selectCount(any())).thenReturn(1L);
        SpacePermissionUpdateParam param = new SpacePermissionUpdateParam();
        param.setRoleCode(AuthorizationService.ROLE_SPACE_VIEWER);

        assertThrows(BusinessException.class, () -> service.updatePermission(12, 2, param));
        verify(bindingMapper, never()).updateById(any(UserSpaceRole.class));
    }

    @Test
    void platformAdminCanRemoveSoleSpaceOwnerRole() {
        when(authorization.isAdmin()).thenReturn(true);
        when(authorization.currentUser()).thenReturn(User.builder().id(1).username("platformAdmin").build());
        when(userMapper.selectById(2)).thenReturn(User.builder().id(2).username("owner2")
                .userType("SYSTEM_USER").build());
        UserSpaceRole binding = UserSpaceRole.builder().id(7L).userId(2).spaceId(12).roleId(10L).build();
        when(bindingMapper.selectOne(any())).thenReturn(binding);
        when(roleMapper.selectById(10L)).thenReturn(SysRole.builder().id(10L)
                .roleCode(AuthorizationService.ROLE_SPACE_ADMIN).build());
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build());

        SpacePermissionUpdateParam param = new SpacePermissionUpdateParam();
        param.setRoleCode(AuthorizationService.ROLE_SPACE_VIEWER);
        service.updatePermission(12, 2, param);

        verify(bindingMapper).updateById(binding);
        verify(bindingMapper, never()).selectCount(any());
    }

    @Test
    void selectingNoPermissionRoleKeepsSpaceBinding() {
        when(authorization.isAdmin()).thenReturn(true);
        when(authorization.currentUser()).thenReturn(User.builder().id(1).username("platformAdmin").build());
        User target = User.builder().id(2).username("member").userType("SYSTEM_USER").build();
        when(userMapper.selectById(2)).thenReturn(target);
        UserSpaceRole binding = UserSpaceRole.builder().id(8L).userId(2).spaceId(12).roleId(11L).build();
        when(bindingMapper.selectOne(any())).thenReturn(binding);
        when(roleMapper.selectById(11L)).thenReturn(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build());
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(12L)
                .roleCode(AuthorizationService.ROLE_NO_PERMISSION).roleType("USER").build());

        SpacePermissionUpdateParam param = new SpacePermissionUpdateParam();
        param.setRoleCode(AuthorizationService.ROLE_NO_PERMISSION);

        service.updatePermission(12, 2, param);

        assertEquals(12L, binding.getRoleId());
        verify(bindingMapper).updateById(binding);
        verify(bindingMapper, never()).deleteById(8L);
    }
}
