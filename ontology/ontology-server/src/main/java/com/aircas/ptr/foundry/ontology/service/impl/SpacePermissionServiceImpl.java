package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.model.enums.UserTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.SpacePermissionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.SysPermission;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.model.vo.CurrentSpacePermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.PermissionSpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.SpacePermissionVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.SpacePermissionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SpacePermissionServiceImpl implements SpacePermissionService {

    private final UserSpaceRoleMapper userSpaceRoleMapper;
    private final OntologySpaceMapper spaceMapper;
    private final UserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final AuthorizationService authorizationService;

    @Override
    public List<PermissionSpaceVO> listManagedSpaces(Integer spaceId, String displayName,
                                                     String apiName, Integer type) {
        List<Integer> ids = authorizationService.managedSpaceIds();
        if (ids != null && ids.isEmpty()) {
            return List.of();
        }
        List<OntologySpace> spaces = spaceMapper.selectList(new LambdaQueryWrapper<OntologySpace>()
                .in(ids != null, OntologySpace::getId, ids)
                .eq(spaceId != null, OntologySpace::getId, spaceId)
                .like(displayName != null && !displayName.isBlank(), OntologySpace::getDisplayName,
                        displayName == null ? "" : displayName.trim())
                .like(apiName != null && !apiName.isBlank(), OntologySpace::getApiName,
                        apiName == null ? "" : apiName.trim())
                .eq(type != null, OntologySpace::getType, type)
                .orderByDesc(OntologySpace::getId));
        if (spaces.isEmpty()) {
            return List.of();
        }
        return spaces.stream().map(space -> PermissionSpaceVO.builder()
                .spaceId(space.getId())
                .displayName(space.getDisplayName())
                .apiName(space.getApiName())
                .description(space.getDescription())
                .iconUrl(space.getIcon())
                .type(space.getType())
                .creatorUsername(space.getUsername())
                .createTime(space.getCreateTime())
                .updateTime(space.getUpdateTime())
                .build()).toList();
    }

    @Override
    public List<SpacePermissionVO> listSpaceUsers(Integer spaceId, String username, String userType,
                                                 String roleCode) {
        authorizationService.requireSpaceManager(spaceId);
        boolean admin = authorizationService.isAdmin();
        Map<Integer, UserSpaceRole> byUser = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getSpaceId, spaceId))
                .stream().collect(Collectors.toMap(UserSpaceRole::getUserId, b -> b, (a, b) -> a));
        // 平台管理员是全局绑定（space_id 为空），也需要出现在每个空间的用户列表中。
        SysRole platformAdminRole = findRole(AuthorizationService.ROLE_PLATFORM_ADMIN);
        if (platformAdminRole != null) {
            userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                            .eq(UserSpaceRole::getRoleId, platformAdminRole.getId())
                            .isNull(UserSpaceRole::getSpaceId))
                    .forEach(binding -> byUser.putIfAbsent(binding.getUserId(), binding));
        }
        if (byUser.isEmpty()) {
            return List.of();
        }
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .in(User::getId, byUser.keySet())
                .like(username != null && !username.isBlank(), User::getUsername,
                        username == null ? "" : username.trim())
                .eq(userType != null && !userType.isBlank(), User::getUserType,
                        userType == null ? "" : userType.trim().toUpperCase())
                .ne(!admin, User::getUserType, UserTypeEnum.OPENAPI_USER.getValue())
                .orderByAsc(User::getId));
        Map<Long, SysRole> roles = loadRoles(byUser.values());
        return users.stream().filter(user -> admin || !isOpenApiUser(user)).map(user -> {
            UserSpaceRole binding = byUser.get(user.getId());
            SysRole role = binding == null ? null : roles.get(binding.getRoleId());
            return toVO(spaceId, user, binding, role);
        }).filter(user -> roleCode == null || roleCode.isBlank()
                || (user.getRoleCode() != null
                && user.getRoleCode().toUpperCase().contains(roleCode.trim().toUpperCase())))
                .toList();
    }

    @Override
    public SpacePermissionVO getPermission(Integer spaceId, Integer userId) {
        authorizationService.requireSpaceManager(spaceId);
        User user = getUser(userId);
        boolean admin = authorizationService.isAdmin();
        requireVisibleToOperator(user, admin);
        UserSpaceRole binding = findBinding(spaceId, userId);
        if (binding == null) {
            // 平台管理员角色是全局绑定，详情接口也要返回它，和用户列表保持一致。
            binding = findGlobalPlatformAdminBinding(userId);
        }
        if (!admin && binding == null) {
            denyOwnerOperation();
        }
        SysRole role = binding == null ? null : roleMapper.selectById(binding.getRoleId());
        return toVO(spaceId, user, binding, role);
    }

    @Override
    public CurrentSpacePermissionVO getCurrentPermission(Integer spaceId) {
        authorizationService.requireSpacePermission(spaceId,
                AuthorizationService.ResourceType.SPACE,
                AuthorizationService.Operation.READ);
        User user = authorizationService.currentUser();
        boolean admin = authorizationService.isAdmin(user.getId());
        if (admin) {
            List<String> allCodes = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                            .orderByAsc(SysPermission::getSortOrder)
                            .orderByAsc(SysPermission::getId))
                    .stream().map(SysPermission::getPermissionCode).toList();
            return buildCurrent(spaceId, user.getId(), null, AuthorizationService.ROLE_PLATFORM_ADMIN,
                    "平台管理员", allCodes);
        }
        SysRole role = authorizationService.getSpaceRole(spaceId, user.getId());
        Set<String> codes = authorizationService.getPermissionCodes(spaceId, user.getId());
        return buildCurrent(spaceId, user.getId(), role == null ? null : role.getId(),
                role == null ? null : role.getRoleCode(),
                role == null ? null : role.getRoleName(),
                List.copyOf(codes));
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void updatePermission(Integer spaceId, Integer userId, SpacePermissionUpdateParam param) {
        authorizationService.requireSpaceManager(spaceId);
        User target = getUser(userId);
        boolean admin = authorizationService.isAdmin();
        requireVisibleToOperator(target, admin);
        if (authorizationService.currentUser().getId().equals(userId)
                || "admin".equalsIgnoreCase(target.getUsername())) {
            denyOwnerOperation();
        }
        UserSpaceRole existing = findBinding(spaceId, userId);
        if (!admin) {
            if (existing == null) {
                denyOwnerOperation();
            }
            if (isProtectedForOwner(target) || authorizationService.currentUser().getId().equals(userId)) {
                denyOwnerOperation();
            }
            PreconditionUtils.checkArgument(AuthorizationService.ROLE_SPACE_VIEWER.equalsIgnoreCase(param.getRoleCode())
                            || AuthorizationService.ROLE_SPACE_EDITOR.equalsIgnoreCase(param.getRoleCode())
                            || AuthorizationService.ROLE_NO_PERMISSION.equalsIgnoreCase(param.getRoleCode()),
                    "空间管理员只能设置无权限、空间读或空间写角色", HttpStatus.FORBIDDEN);
        }
        SysRole role = findRole(param.getRoleCode().trim().toUpperCase());
        PreconditionUtils.checkArgument(role != null, "角色不存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(!AuthorizationService.ROLE_PLATFORM_ADMIN.equals(role.getRoleCode()),
                "平台管理员不能在空间中绑定，请在用户管理中设置", HttpStatus.BAD_REQUEST);
        validateRoleForUser(target, role);
        SysRole existingRole = existing == null ? null : roleMapper.selectById(existing.getRoleId());
        boolean touchesSpaceAdmin = AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())
                || (existingRole != null
                && AuthorizationService.ROLE_SPACE_ADMIN.equals(existingRole.getRoleCode()));
        if (touchesSpaceAdmin && !authorizationService.isAdmin()) {
            throw new BusinessException("空间管理员只能由平台管理员调整",
                    ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
        }
        Integer operatorId = authorizationService.currentUser().getId();
        if (existing == null) {
            userSpaceRoleMapper.insert(UserSpaceRole.builder()
                    .spaceId(spaceId)
                    .userId(userId)
                    .roleId(role.getId())
                    .grantedBy(operatorId)
                    .build());
        } else {
            existing.setRoleId(role.getId()).setGrantedBy(operatorId);
            userSpaceRoleMapper.updateById(existing);
        }
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void deletePermission(Integer spaceId, Integer userId) {
        authorizationService.requireSpaceManager(spaceId);
        User target = getUser(userId);
        boolean admin = authorizationService.isAdmin();
        requireVisibleToOperator(target, admin);
        if (authorizationService.currentUser().getId().equals(userId)
                || "admin".equalsIgnoreCase(target.getUsername())
                || (!admin && isProtectedForOwner(target))) {
            denyOwnerOperation();
        }
        UserSpaceRole existing = findBinding(spaceId, userId);
        if (existing == null) {
            return;
        }
        SysRole role = roleMapper.selectById(existing.getRoleId());
        if (role != null && AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())) {
            if (!admin) {
                throw new BusinessException("空间管理员只能由平台管理员调整",
                        ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
            }
        }
        userSpaceRoleMapper.deleteById(existing.getId());
    }

    private User getUser(Integer userId) {
        User user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        return user;
    }

    private boolean isOpenApiUser(User user) {
        return UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType());
    }

    private void requireVisibleToOperator(User user, boolean admin) {
        if (!admin && isOpenApiUser(user)) {
            denyOwnerOperation();
        }
    }

    private boolean isProtectedForOwner(User user) {
        if (authorizationService.isAdmin(user.getId())) {
            return true;
        }
        SysRole ownerRole = findRole(AuthorizationService.ROLE_SPACE_ADMIN);
        return ownerRole != null && userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, user.getId())
                .eq(UserSpaceRole::getRoleId, ownerRole.getId())) > 0;
    }

    private void denyOwnerOperation() {
        throw new BusinessException("只能管理本空间的普通成员", ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
    }

    private UserSpaceRole findBinding(Integer spaceId, Integer userId) {
        return userSpaceRoleMapper.selectOne(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getSpaceId, spaceId)
                .eq(UserSpaceRole::getUserId, userId)
                .orderByAsc(UserSpaceRole::getId)
                .last("limit 1"));
    }

    private UserSpaceRole findGlobalPlatformAdminBinding(Integer userId) {
        SysRole platformAdminRole = findRole(AuthorizationService.ROLE_PLATFORM_ADMIN);
        if (platformAdminRole == null) {
            return null;
        }
        return userSpaceRoleMapper.selectOne(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, userId)
                .eq(UserSpaceRole::getRoleId, platformAdminRole.getId())
                .isNull(UserSpaceRole::getSpaceId)
                .last("limit 1"));
    }

    private SysRole findRole(String roleCode) {
        return roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .last("limit 1"));
    }

    private void validateRoleForUser(User user, SysRole role) {
        String expected = UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType())
                ? "OPENAPI" : "USER";
        PreconditionUtils.checkArgument(expected.equals(role.getRoleType()),
                "用户类型与角色类型不匹配", HttpStatus.BAD_REQUEST);
    }

    private Map<Long, SysRole> loadRoles(java.util.Collection<UserSpaceRole> bindings) {
        List<Long> roleIds = bindings.stream().map(UserSpaceRole::getRoleId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (roleIds.isEmpty()) {
            return Map.of();
        }
        return roleMapper.selectBatchIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, r -> r));
    }

    private CurrentSpacePermissionVO buildCurrent(Integer spaceId, Integer userId, Long roleId,
                                                  String roleCode, String roleName, List<String> codes) {
        Set<String> set = new HashSet<>(codes);
        return CurrentSpacePermissionVO.builder()
                .spaceId(spaceId)
                .userId(userId)
                .roleId(roleId)
                .roleCode(roleCode)
                .roleName(roleName)
                .permissions(codes)
                .space(flags(set, "SPACE"))
                .object(flags(set, "OBJECT"))
                .relation(flags(set, "RELATION"))
                .function(flags(set, "FUNCTION"))
                .action(flags(set, "ACTION"))
                .schedule(flags(set, "SCHEDULE"))
                .build();
    }

    private CurrentSpacePermissionVO.PermissionFlags flags(Set<String> codes, String resourceType) {
        boolean write = codes.contains(resourceType + "_WRITE");
        boolean read = write || codes.contains(resourceType + "_READ");
        return CurrentSpacePermissionVO.PermissionFlags.builder()
                .read(read)
                .write(write)
                .build();
    }

    private SpacePermissionVO toVO(Integer spaceId, User user, UserSpaceRole binding, SysRole role) {
        if (binding == null) {
            return SpacePermissionVO.builder()
                    .spaceId(spaceId)
                    .userId(user.getId())
                    .username(user.getUsername())
                    .userType(user.getUserType())
                    .permissions(List.of())
                    .build();
        }
        List<String> codes = authorizationService.permissionCodesForRole(binding.getRoleId())
                .stream().toList();
        return SpacePermissionVO.builder()
                .spaceId(spaceId)
                .userId(user.getId())
                .username(user.getUsername())
                .userType(user.getUserType())
                .roleId(binding.getRoleId())
                .roleCode(role == null ? null : role.getRoleCode())
                .roleName(role == null ? null : role.getRoleName())
                .permissions(codes)
                .grantedBy(binding.getGrantedBy())
                .createTime(binding.getCreateTime())
                .updateTime(binding.getUpdateTime())
                .build();
    }
}
