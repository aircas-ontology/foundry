package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.model.enums.UserTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.SpaceOwnerUpdateParam;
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
    public List<PermissionSpaceVO> listManagedSpaces() {
        List<Integer> ids = authorizationService.managedSpaceIds();
        List<OntologySpace> spaces = ids == null
                ? spaceMapper.selectList(new LambdaQueryWrapper<OntologySpace>().orderByDesc(OntologySpace::getId))
                : ids.isEmpty() ? List.of() : spaceMapper.selectBatchIds(ids);
        if (spaces.isEmpty()) {
            return List.of();
        }
        List<Integer> spaceIds = spaces.stream().map(OntologySpace::getId).toList();
        SysRole spaceAdmin = findRole(AuthorizationService.ROLE_SPACE_ADMIN);
        Map<Integer, List<Integer>> owners = spaceAdmin == null ? Map.of()
                : userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .in(UserSpaceRole::getSpaceId, spaceIds)
                        .eq(UserSpaceRole::getRoleId, spaceAdmin.getId()))
                .stream().collect(Collectors.groupingBy(UserSpaceRole::getSpaceId,
                        Collectors.mapping(UserSpaceRole::getUserId, Collectors.toList())));
        return spaces.stream().map(space -> PermissionSpaceVO.builder()
                .spaceId(space.getId())
                .displayName(space.getDisplayName())
                .apiName(space.getApiName())
                .description(space.getDescription())
                .iconUrl(space.getIcon())
                .type(space.getType())
                .creatorUsername(space.getUsername())
                .ownerUserIds(owners.getOrDefault(space.getId(), List.of()))
                .createTime(space.getCreateTime())
                .updateTime(space.getUpdateTime())
                .build()).toList();
    }

    @Override
    public List<SpacePermissionVO> listSpaceUsers(Integer spaceId) {
        authorizationService.requireSpaceManager(spaceId);
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>().orderByAsc(User::getId));
        Map<Integer, UserSpaceRole> byUser = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getSpaceId, spaceId))
                .stream().collect(Collectors.toMap(UserSpaceRole::getUserId, b -> b, (a, b) -> a));
        Map<Long, SysRole> roles = loadRoles(byUser.values());
        return users.stream().map(user -> {
            UserSpaceRole binding = byUser.get(user.getId());
            SysRole role = binding == null ? null : roles.get(binding.getRoleId());
            return toVO(spaceId, user, binding, role);
        }).toList();
    }

    @Override
    public SpacePermissionVO getPermission(Integer spaceId, Integer userId) {
        authorizationService.requireSpaceManager(spaceId);
        User user = getUser(userId);
        UserSpaceRole binding = findBinding(spaceId, userId);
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
        SysRole role = findRole(param.getRoleCode().trim().toUpperCase());
        PreconditionUtils.checkArgument(role != null, "角色不存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(!AuthorizationService.ROLE_PLATFORM_ADMIN.equals(role.getRoleCode()),
                "平台管理员不能在空间中绑定，请在用户管理中设置", HttpStatus.BAD_REQUEST);
        validateRoleForUser(target, role);
        UserSpaceRole existing = findBinding(spaceId, userId);
        SysRole existingRole = existing == null ? null : roleMapper.selectById(existing.getRoleId());
        boolean touchesSpaceAdmin = AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())
                || (existingRole != null
                && AuthorizationService.ROLE_SPACE_ADMIN.equals(existingRole.getRoleCode()));
        if (touchesSpaceAdmin && !authorizationService.isAdmin()) {
            throw new BusinessException("空间管理员只能由平台管理员调整",
                    ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
        }
        if (existingRole != null && AuthorizationService.ROLE_SPACE_ADMIN.equals(existingRole.getRoleCode())
                && !AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())) {
            long adminCount = userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                    .eq(UserSpaceRole::getSpaceId, spaceId)
                    .eq(UserSpaceRole::getRoleId, existingRole.getId()));
            PreconditionUtils.checkArgument(adminCount > 1, "空间至少需要保留一个空间管理员", HttpStatus.BAD_REQUEST);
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
        UserSpaceRole existing = findBinding(spaceId, userId);
        if (existing == null) {
            return;
        }
        SysRole role = roleMapper.selectById(existing.getRoleId());
        if (role != null && AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())) {
            if (!authorizationService.isAdmin()) {
                throw new BusinessException("空间管理员只能由平台管理员调整",
                        ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
            }
            long adminCount = userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                    .eq(UserSpaceRole::getSpaceId, spaceId)
                    .eq(UserSpaceRole::getRoleId, role.getId()));
            PreconditionUtils.checkArgument(adminCount > 1, "空间至少需要保留一个空间管理员", HttpStatus.BAD_REQUEST);
        }
        userSpaceRoleMapper.deleteById(existing.getId());
    }

    @Override
    public List<Integer> listOwners(Integer spaceId) {
        authorizationService.requireSpaceManager(spaceId);
        SysRole spaceAdmin = findRole(AuthorizationService.ROLE_SPACE_ADMIN);
        if (spaceAdmin == null) {
            return List.of();
        }
        return userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getSpaceId, spaceId)
                        .eq(UserSpaceRole::getRoleId, spaceAdmin.getId())
                        .orderByAsc(UserSpaceRole::getUserId))
                .stream().map(UserSpaceRole::getUserId).toList();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void replaceOwners(Integer spaceId, SpaceOwnerUpdateParam param) {
        authorizationService.requireAdmin();
        if (spaceMapper.selectById(spaceId) == null) {
            PreconditionUtils.checkArgument(false, "空间不存在", HttpStatus.BAD_REQUEST);
        }
        SysRole spaceAdmin = findRole(AuthorizationService.ROLE_SPACE_ADMIN);
        PreconditionUtils.checkNotNull(spaceAdmin, "预置空间管理员角色不存在", HttpStatus.INTERNAL_SERVER_ERROR);
        Set<Integer> targetIds = new HashSet<>(param.getUserIds());
        List<User> users = userMapper.selectBatchIds(targetIds);
        PreconditionUtils.checkArgument(users.size() == targetIds.size(), "Owner 用户不存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(users.stream().allMatch(u ->
                        !UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(u.getUserType())),
                "OPENAPI_USER 不能成为空间管理员", HttpStatus.BAD_REQUEST);

        Integer operatorId = authorizationService.currentUser().getId();
        List<UserSpaceRole> existingRows = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getSpaceId, spaceId));
        Map<Integer, UserSpaceRole> byUser = existingRows.stream()
                .collect(Collectors.toMap(UserSpaceRole::getUserId, b -> b, (a, b) -> a));
        for (Integer userId : targetIds) {
            UserSpaceRole row = byUser.get(userId);
            if (row == null) {
                userSpaceRoleMapper.insert(UserSpaceRole.builder()
                        .spaceId(spaceId)
                        .userId(userId)
                        .roleId(spaceAdmin.getId())
                        .grantedBy(operatorId)
                        .build());
            } else {
                row.setRoleId(spaceAdmin.getId()).setGrantedBy(operatorId);
                userSpaceRoleMapper.updateById(row);
            }
        }
        for (UserSpaceRole row : existingRows) {
            if (spaceAdmin.getId().equals(row.getRoleId()) && !targetIds.contains(row.getUserId())) {
                userSpaceRoleMapper.deleteById(row.getId());
            }
        }
    }

    private User getUser(Integer userId) {
        User user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        return user;
    }

    private UserSpaceRole findBinding(Integer spaceId, Integer userId) {
        return userSpaceRoleMapper.selectOne(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getSpaceId, spaceId)
                .eq(UserSpaceRole::getUserId, userId)
                .orderByAsc(UserSpaceRole::getId)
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
