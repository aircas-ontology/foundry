package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserPasswordParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.UserSpaceRoleParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.model.vo.AdminUserVO;
import com.aircas.ptr.foundry.ontology.model.vo.RoleVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.RoleService;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserManagementScopeTest {

    private final UserMapper userMapper = mock(UserMapper.class);
    private final UserSpaceRoleMapper bindingMapper = mock(UserSpaceRoleMapper.class);
    private final SysRoleMapper roleMapper = mock(SysRoleMapper.class);
    private final OntologySpaceMapper spaceMapper = mock(OntologySpaceMapper.class);
    private final AuthorizationService authorization = mock(AuthorizationService.class);
    private final RoleService roleService = mock(RoleService.class);
    private final UserServiceImpl service = new UserServiceImpl(userMapper, bindingMapper, roleMapper,
            spaceMapper, mock(JwtUtil.class), authorization, roleService);

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, UserSpaceRole.class);
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void ownerSeesMembersAndOtherOwnersButCannotEditOwners() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        when(userMapper.selectList(any())).thenReturn(List.of(
                user(1, "owner1"), user(2, "owner2"), user(3, "member"), user(4, "outside")));
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                binding(1, 12, 10), binding(2, 12, 10),
                binding(3, 12, 11), binding(3, 34, 11), binding(4, 34, 11)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(
                SysRole.builder().id(10L).roleCode(AuthorizationService.ROLE_SPACE_ADMIN).build(),
                SysRole.builder().id(11L).roleCode(AuthorizationService.ROLE_SPACE_VIEWER).build()));
        when(spaceMapper.selectBatchIds(any())).thenReturn(List.of());

        List<AdminUserVO> result = service.adminList(null, null, null, null);

        assertEquals(List.of(1, 2, 3), result.stream().map(AdminUserVO::getId).toList());
        assertFalse(result.get(0).isEditable());
        assertFalse(result.get(1).isEditable());
        assertTrue(result.get(2).isEditable());
        assertFalse(result.get(2).isDeletable());
        assertEquals(1, result.get(2).getSpaceRoles().size());
        assertEquals(List.of(1, 2, 3), service.adminList(null, "SYSTEM_USER", null, null)
                .stream().map(AdminUserVO::getId).toList());
        assertTrue(service.adminList(null, null, 34, null).isEmpty());
        assertEquals(List.of(3), service.adminList(null, null, 12,
                AuthorizationService.ROLE_SPACE_VIEWER).stream().map(AdminUserVO::getId).toList());

        when(userMapper.selectById(3)).thenReturn(user(3, "member"));
        assertNull(service.adminDetail(3).getOpenapiKey());

        UserContextHolder.set(UserContextDTO.builder().userId(2).username("owner2").build());
        assertTrue(service.adminList(null, null, null, null).stream()
                .filter(item -> item.getId().equals(3)).findFirst().orElseThrow().isEditable());
    }

    @Test
    void openApiUserCanOnlyBeCreatedAndViewedByPlatformAdmin() {
        UserContextHolder.set(UserContextDTO.builder().userId(99).username("platformAdmin").build());
        when(authorization.isAdmin()).thenReturn(true);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User created = invocation.getArgument(0);
            created.setId(9);
            return 1;
        });
        when(bindingMapper.selectList(any())).thenReturn(List.of());
        AdminUserCreateParam param = new AdminUserCreateParam();
        param.setUserType("OPENAPI_USER");

        assertThrows(BusinessException.class, () -> service.adminCreate(param));
        param.setUsername("api-user");
        AdminUserVO created = service.adminCreate(param);
        assertNotNull(created.getOpenapiKey());
        User stored = User.builder().id(9).username(created.getUsername())
                .userType("OPENAPI_USER").openapiKey(created.getOpenapiKey()).build();
        when(userMapper.selectList(any())).thenReturn(List.of(stored));
        when(userMapper.selectById(9)).thenReturn(stored);

        assertNull(service.adminList(null, null, null, null).get(0).getOpenapiKey());
        assertEquals(created.getOpenapiKey(), service.adminDetail(9).getOpenapiKey());

        when(authorization.isAdmin()).thenReturn(false);
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        assertTrue(service.adminList(null, null, null, null).isEmpty());
        assertThrows(BusinessException.class, () -> service.adminDetail(9));
    }

    @Test
    void ownerCannotCreateOpenApiUserWithoutRoles() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        AdminUserCreateParam param = new AdminUserCreateParam();
        param.setUserType("openapi_user");

        assertThrows(BusinessException.class, () -> service.adminCreate(param));

        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void ownerCannotSeeOrManageBoundOpenApiUser() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        User apiUser = User.builder().id(9).username("api-user")
                .userType("OPENAPI_USER").openapiKey("fk_private").build();
        when(userMapper.selectList(any())).thenReturn(List.of(apiUser));
        when(userMapper.selectById(9)).thenReturn(apiUser);
        when(bindingMapper.selectList(any())).thenReturn(List.of(binding(9, 12, 13)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(SysRole.builder().id(13L)
                .roleCode(AuthorizationService.ROLE_SPACE_ALL_READ).roleType("OPENAPI").build()));
        when(spaceMapper.selectBatchIds(any())).thenReturn(List.of());

        assertTrue(service.adminList(null, null, null, null).isEmpty());
        assertThrows(BusinessException.class, () -> service.adminDetail(9));
        assertThrows(BusinessException.class, () -> service.adminUpdate(9, new AdminUserUpdateParam()));
        assertThrows(BusinessException.class, () -> service.adminDelete(9));
        AdminUserPasswordParam password = new AdminUserPasswordParam();
        password.setPassword("new-password");
        assertThrows(BusinessException.class, () -> service.resetPassword(9, password));
        verify(userMapper, never()).deleteById(9);
        verify(userMapper, never()).updateById(apiUser);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void ownerCannotDeleteCrossSpaceUserAndUpdateKeepsOtherSpaceBinding() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        when(userMapper.selectById(3)).thenReturn(user(3, "member"));
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                binding(3, 12, 11), binding(3, 34, 11)));
        SysRole viewer = SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build();
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(viewer));
        when(roleMapper.selectOne(any())).thenReturn(viewer);
        when(spaceMapper.selectBatchIds(any())).thenReturn(List.of());
        when(spaceMapper.selectById(12)).thenReturn(OntologySpace.builder().id(12).build());

        assertThrows(BusinessException.class, () -> service.adminDelete(3));
        verify(userMapper, never()).deleteById(3);

        UserSpaceRoleParam assignment = new UserSpaceRoleParam();
        assignment.setSpaceId(12);
        assignment.setRoleCode(AuthorizationService.ROLE_SPACE_VIEWER);
        AdminUserUpdateParam update = new AdminUserUpdateParam();
        update.setSpaceRoles(List.of(assignment));
        service.adminUpdate(3, update);

        ArgumentCaptor<LambdaQueryWrapper> deleteScope = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(bindingMapper).delete(deleteScope.capture());
        String sql = deleteScope.getValue().getSqlSegment().toLowerCase();
        assertTrue(sql.contains("space_id in"), sql);
        assertTrue(sql.contains("user_id ="), sql);
    }

    @Test
    void ownerCanEditUserInOwnedSpaceWithPictureFromEditForm() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        User member = user(3, "member").setPicture("old-avatar");
        when(userMapper.selectById(3)).thenReturn(member);
        when(bindingMapper.selectList(any())).thenReturn(List.of(binding(3, 12, 11)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).build()));
        when(spaceMapper.selectBatchIds(any())).thenReturn(List.of());
        AdminUserUpdateParam update = new AdminUserUpdateParam();
        update.setPicture("new-avatar");

        service.adminUpdate(3, update);

        assertEquals("new-avatar", member.getPicture());
        verify(userMapper).updateById(member);
    }

    @Test
    void ownerCanResubmitUnchangedPictureButCannotChangeCrossSpaceUserPicture() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        User member = user(3, "member").setPicture("old-avatar");
        when(userMapper.selectById(3)).thenReturn(member);
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                binding(3, 12, 11), binding(3, 34, 11)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).build()));
        when(spaceMapper.selectBatchIds(any())).thenReturn(List.of());
        AdminUserUpdateParam update = new AdminUserUpdateParam();
        update.setPicture("old-avatar");

        service.adminUpdate(3, update);

        update.setPicture("new-avatar");
        assertThrows(BusinessException.class, () -> service.adminUpdate(3, update));
        assertEquals("old-avatar", member.getPicture());
        verify(userMapper).updateById(member);
    }

    @Test
    void ownerCanCreateUserWithReadRoleInOwnedSpace() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User created = invocation.getArgument(0);
            created.setId(9);
            return 1;
        });
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build());
        when(spaceMapper.selectById(12)).thenReturn(OntologySpace.builder().id(12).build());
        when(bindingMapper.selectList(any())).thenReturn(List.of());

        AdminUserCreateParam param = userCreation(12, AuthorizationService.ROLE_SPACE_VIEWER);
        service.adminCreate(param);

        verify(bindingMapper).insert(any(UserSpaceRole.class));
    }

    @Test
    void ownerCanCreateUserInManagedTopic() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12, 13));
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User created = invocation.getArgument(0);
            created.setId(9);
            return 1;
        });
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(11L)
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER).roleType("USER").build());
        when(spaceMapper.selectById(13)).thenReturn(OntologySpace.builder().id(13)
                .parentSpaceId(12).type(1).build());
        when(bindingMapper.selectList(any())).thenReturn(List.of());

        service.adminCreate(userCreation(13, AuthorizationService.ROLE_SPACE_VIEWER));

        ArgumentCaptor<UserSpaceRole> createdRole = ArgumentCaptor.forClass(UserSpaceRole.class);
        verify(bindingMapper).insert(createdRole.capture());
        assertEquals(13, createdRole.getValue().getSpaceId());
    }

    @Test
    void loginDataIncludesPictureForRegularUser() {
        when(userMapper.selectOne(any())).thenReturn(user(7, "member")
                .setPicture("https://example.com/member.png"));
        when(bindingMapper.selectList(any())).thenReturn(List.of());

        assertEquals("https://example.com/member.png", service.loginData("member").getPicture());
    }

    @Test
    void loginDataIncludesPictureForPlatformAdmin() {
        when(userMapper.selectOne(any())).thenReturn(user(7, "platformAdmin")
                .setPicture("https://example.com/admin.png"));
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                UserSpaceRole.builder().userId(7).roleId(10L).build()));
        when(roleMapper.selectById(10L)).thenReturn(SysRole.builder().id(10L)
                .roleCode(AuthorizationService.ROLE_PLATFORM_ADMIN).build());

        assertEquals("https://example.com/admin.png",
                service.loginData("platformAdmin").getPicture());
    }

    @Test
    void assignableRolesUsesSharedRoleListForBothUserTypes() {
        when(roleService.list("USER", null, null)).thenReturn(List.of(RoleVO.builder()
                .roleCode(AuthorizationService.ROLE_SPACE_VIEWER)
                .roleName("空间读").roleType("USER").build()));
        when(roleService.list("OPENAPI", null, null)).thenReturn(List.of(RoleVO.builder()
                .roleCode(AuthorizationService.ROLE_SPACE_ALL_READ)
                .roleName("空间读").roleType("OPENAPI").build()));

        assertEquals(AuthorizationService.ROLE_SPACE_VIEWER,
                service.assignableRoles("SYSTEM_USER").get(0).roleCode());
        assertEquals(AuthorizationService.ROLE_SPACE_ALL_READ,
                service.assignableRoles("OPENAPI_USER").get(0).roleCode());
        verify(authorization).requireAdmin();
        verify(roleService).list("USER", null, null);
        verify(roleService).list("OPENAPI", null, null);
    }

    @Test
    void ownerCannotRequestOpenApiAssignableRoles() {
        doThrow(new BusinessException("只有平台管理员", org.springframework.http.HttpStatus.FORBIDDEN))
                .when(authorization).requireAdmin();

        assertThrows(BusinessException.class, () -> service.assignableRoles("OPENAPI_USER"));

        verify(roleService, never()).list("OPENAPI", null, null);
    }

    @Test
    void ownerCannotAssignRoleOutsideOwnedSpaceOrAssignOwnerRole() {
        UserContextHolder.set(UserContextDTO.builder().userId(1).username("owner1").build());
        when(authorization.managedSpaceIds()).thenReturn(List.of(12));

        assertThrows(BusinessException.class, () ->
                service.adminCreate(userCreation(34, AuthorizationService.ROLE_SPACE_VIEWER)));
        assertThrows(BusinessException.class, () ->
                service.adminCreate(userCreation(12, AuthorizationService.ROLE_SPACE_ADMIN)));
        verify(bindingMapper, never()).insert(any(UserSpaceRole.class));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void changingOwnPasswordUpdatesPasswordConditionally() {
        String oldHash = new BCryptPasswordEncoder().encode("old-password");
        when(authorization.currentUser()).thenReturn(User.builder().id(7).username("alice")
                .userType("SYSTEM_USER").password(oldHash).build());
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

        service.changeOwnPassword("old-password", "new-password");

        ArgumentCaptor<LambdaUpdateWrapper> update = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(userMapper).update(isNull(), update.capture());
        assertTrue(update.getValue().getSqlSet().contains("password"));
        assertTrue(update.getValue().getSqlSegment().contains("password"));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void resettingPasswordUpdatesPassword() {
        UserContextHolder.set(UserContextDTO.builder().userId(99).username("platformAdmin").build());
        when(authorization.isAdmin()).thenReturn(true);
        when(userMapper.selectById(7)).thenReturn(User.builder().id(7).username("alice")
                .userType("SYSTEM_USER").build());
        when(bindingMapper.selectList(any())).thenReturn(List.of());
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        AdminUserPasswordParam param = new AdminUserPasswordParam();
        param.setPassword("new-password");

        service.resetPassword(7, param);

        ArgumentCaptor<LambdaUpdateWrapper> update = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(userMapper).update(isNull(), update.capture());
        assertTrue(update.getValue().getSqlSet().contains("password"));
    }

    private AdminUserCreateParam userCreation(int spaceId, String roleCode) {
        UserSpaceRoleParam assignment = new UserSpaceRoleParam();
        assignment.setSpaceId(spaceId);
        assignment.setRoleCode(roleCode);
        AdminUserCreateParam param = new AdminUserCreateParam();
        param.setUsername("new-member");
        param.setPassword("password");
        param.setSpaceRoles(List.of(assignment));
        return param;
    }

    private User user(int id, String name) {
        return User.builder().id(id).username(name).userType("SYSTEM_USER").build();
    }

    private UserSpaceRole binding(int userId, int spaceId, long roleId) {
        return UserSpaceRole.builder().userId(userId).spaceId(spaceId).roleId(roleId).build();
    }
}
