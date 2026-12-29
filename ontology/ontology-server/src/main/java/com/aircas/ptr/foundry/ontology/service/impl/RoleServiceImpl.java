package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.model.param.RoleCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.RoleUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.SysPermission;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.SysRolePermission;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.model.vo.PermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.RolePermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.RoleVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRolePermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.RoleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements RoleService {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final UserSpaceRoleMapper userSpaceRoleMapper;
    private final AuthorizationService authorizationService;

    /** 用户建/编辑共用角色列表：平台管理员可看全部，空间 owner 只看普通用户的预置空间读写角色。 */
    @Override
    public List<RoleVO> list(String roleType, String roleCode, String roleName) {
        boolean admin = authorizationService.isAdmin();
        if (!admin) {
            List<Integer> managedSpaceIds = authorizationService.managedSpaceIds();
            PreconditionUtils.checkArgument(managedSpaceIds != null && !managedSpaceIds.isEmpty(),
                    "只有平台管理员或空间管理员可以查看角色", HttpStatus.FORBIDDEN);
        }
        // 空间管理员也需要看到权限定义及当前角色的 selected 状态，供角色选择页完整展示。
        List<SysPermission> allPermissions = loadAllPermissions();
        String normalizedRoleType = roleType == null || roleType.isBlank() ? null : roleType.trim().toUpperCase();
        if (!admin && normalizedRoleType != null && !"USER".equals(normalizedRoleType)) {
            return List.of();
        }
        LambdaQueryWrapper<SysRole> query = new LambdaQueryWrapper<SysRole>()
                        .eq(normalizedRoleType != null, SysRole::getRoleType, normalizedRoleType);
        if (!admin) {
            query.eq(SysRole::getRoleType, "USER");
            query.in(SysRole::getRoleCode, List.of(
                    AuthorizationService.ROLE_SPACE_VIEWER,
                    AuthorizationService.ROLE_SPACE_EDITOR,
                    AuthorizationService.ROLE_NO_PERMISSION));
        }
        return roleMapper.selectList(query
                        .like(roleCode != null && !roleCode.isBlank(), SysRole::getRoleCode,
                                roleCode == null ? "" : roleCode.trim().toUpperCase(Locale.ROOT))
                        .like(roleName != null && !roleName.isBlank(), SysRole::getRoleName,
                                roleName == null ? "" : roleName.trim())
                        .orderByAsc(SysRole::getRoleType)
                        .orderByAsc(SysRole::getId))
                .stream()
                .filter(role -> admin || ("USER".equals(role.getRoleType())
                        && (AuthorizationService.ROLE_SPACE_VIEWER.equals(role.getRoleCode())
                        || AuthorizationService.ROLE_SPACE_EDITOR.equals(role.getRoleCode())
                        || AuthorizationService.ROLE_NO_PERMISSION.equals(role.getRoleCode()))))
                .map(role -> toVO(role, allPermissions)).toList();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public RoleVO create(RoleCreateParam param) {
        authorizationService.requireAdmin();
        String code = param.getRoleCode().trim().toUpperCase();
        String type = param.getRoleType() == null || param.getRoleType().isBlank()
                ? "USER" : param.getRoleType().trim().toUpperCase();
        PreconditionUtils.checkArgument("USER".equals(type),
                "OpenAPI 角色只能使用预置的 SPACE_ALL_READ 或 SPACE_ALL_WRITE", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(code.matches("[A-Z][A-Z0-9_]{1,63}"),
                "角色编码只能包含大写字母、数字和下划线", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, code)) == 0,
                "角色编码已存在", HttpStatus.CONFLICT);
        List<SysPermission> permissions = resolveAndValidatePermissions(param.getPermissionCodes());
        SysRole role = SysRole.builder()
                .roleCode(code)
                .roleName(param.getRoleName().trim())
                .roleType(type)
                .isBuiltin(false)
                .createdBy(authorizationService.currentUser().getId())
                .build();
        roleMapper.insert(role);
        replaceRolePermissions(role.getId(), permissions);
        return toVO(role, loadAllPermissions());
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public RoleVO update(Long id, RoleUpdateParam param) {
        authorizationService.requireAdmin();
        SysRole role = getRole(id);
        PreconditionUtils.checkArgument(!Boolean.TRUE.equals(role.getIsBuiltin()),
                "预置角色不可修改", HttpStatus.BAD_REQUEST);
        role.setRoleName(param.getRoleName().trim());
        roleMapper.updateById(role);
        if (param.getPermissionCodes() != null) {
            List<SysPermission> permissions = resolveAndValidatePermissions(param.getPermissionCodes());
            replaceRolePermissions(role.getId(), permissions);
        }
        return toVO(role, loadAllPermissions());
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void delete(Long id) {
        authorizationService.requireAdmin();
        SysRole role = getRole(id);
        PreconditionUtils.checkArgument(!Boolean.TRUE.equals(role.getIsBuiltin()),
                "预置角色不可删除", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getRoleId, id)) == 0,
                "角色已被用户使用，不能删除", HttpStatus.BAD_REQUEST);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    public List<PermissionVO> listPermissions() {
        authorizationService.requireAdmin();
        return loadAllPermissions()
                .stream().map(this::toPermissionVO).toList();
    }

    private List<SysPermission> loadAllPermissions() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getSortOrder)
                .orderByAsc(SysPermission::getId));
    }

    private List<SysPermission> resolveAndValidatePermissions(List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return List.of();
        }
        Set<String> codes = permissionCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (codes.isEmpty()) {
            return List.of();
        }
        List<SysPermission> permissions = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .in(SysPermission::getPermissionCode, codes));
        Map<String, SysPermission> byCode = permissions.stream()
                .collect(Collectors.toMap(SysPermission::getPermissionCode, p -> p, (a, b) -> a, LinkedHashMap::new));
        for (String code : codes) {
            PreconditionUtils.checkArgument(byCode.containsKey(code), "权限不存在: " + code, HttpStatus.BAD_REQUEST);
        }
        Map<String, List<SysPermission>> exclusiveGroups = new LinkedHashMap<>();
        for (SysPermission permission : permissions) {
            if (permission.getExclusiveGroup() != null && !permission.getExclusiveGroup().isBlank()) {
                exclusiveGroups.computeIfAbsent(permission.getExclusiveGroup(), key -> new ArrayList<>())
                        .add(permission);
            }
        }
        for (Map.Entry<String, List<SysPermission>> entry : exclusiveGroups.entrySet()) {
            if (entry.getValue().size() > 1) {
                String names = entry.getValue().stream().map(SysPermission::getPermissionName)
                        .collect(Collectors.joining("、"));
                PreconditionUtils.checkArgument(false, "权限互斥，不能同时选择: " + names, HttpStatus.BAD_REQUEST);
            }
        }
        for (SysPermission permission : permissions) {
            if (permission.getRequiredPermissionCodes() == null
                    || permission.getRequiredPermissionCodes().isBlank()) {
                continue;
            }
            for (String required : permission.getRequiredPermissionCodes().split(",")) {
                String requiredCode = required.trim().toUpperCase();
                if (requiredCode.isEmpty()) {
                    continue;
                }
                PreconditionUtils.checkArgument(byCode.containsKey(requiredCode),
                        "权限 " + permission.getPermissionName() + " 需要同时选择 " + requiredCode,
                        HttpStatus.BAD_REQUEST);
            }
        }
        permissions.sort(Comparator.comparing(SysPermission::getSortOrder,
                Comparator.nullsLast(Integer::compareTo)));
        return permissions;
    }

    private void replaceRolePermissions(Long roleId, List<SysPermission> permissions) {
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        for (SysPermission permission : permissions) {
            rolePermissionMapper.insert(SysRolePermission.builder()
                    .roleId(roleId)
                    .permissionId(permission.getId())
                    .build());
        }
    }

    private List<String> rolePermissionCodes(Long roleId) {
        List<SysRolePermission> relations = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> permissionIds = relations.stream().map(SysRolePermission::getPermissionId).toList();
        return permissionMapper.selectBatchIds(permissionIds).stream()
                .sorted(Comparator.comparing(SysPermission::getSortOrder,
                        Comparator.nullsLast(Integer::compareTo)))
                .map(SysPermission::getPermissionCode)
                .toList();
    }

    private SysRole getRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        PreconditionUtils.checkNotNull(role, "角色不存在", HttpStatus.NOT_FOUND);
        return role;
    }

    private RoleVO toVO(SysRole role, List<SysPermission> allPermissions) {
        List<String> codes = rolePermissionCodes(role.getId());
        Set<String> codeSet = new HashSet<>(codes);
        return RoleVO.builder()
                .id(role.getId())
                .roleCode(role.getRoleCode())
                .roleName(role.getRoleName())
                .roleType(role.getRoleType())
                .isBuiltin(role.getIsBuiltin())
                .permissionCodes(codes)
                .permissions(allPermissions.stream()
                        .map(permission -> toRolePermissionVO(permission, codeSet))
                        .toList())
                .createTime(role.getCreateTime())
                .updateTime(role.getUpdateTime())
                .build();
    }

    private RolePermissionVO toRolePermissionVO(SysPermission permission, Set<String> selectedCodes) {
        return RolePermissionVO.builder()
                .permissionCode(permission.getPermissionCode())
                .permissionName(permission.getPermissionName())
                .resourceType(permission.getResourceType())
                .resourceName(resourceName(permission.getResourceType()))
                .operation(permission.getOperation())
                .operationName(operationName(permission.getOperation()))
                .exclusiveGroup(permission.getExclusiveGroup())
                .requiredPermissionCodes(permission.getRequiredPermissionCodes())
                .sortOrder(permission.getSortOrder())
                .selected(selectedCodes.contains(permission.getPermissionCode()))
                .build();
    }

    private String resourceName(String resourceType) {
        if (resourceType == null) {
            return null;
        }
        return switch (resourceType) {
            case "SPACE" -> "空间";
            case "OBJECT" -> "对象";
            case "RELATION" -> "关系";
            case "FUNCTION" -> "函数";
            case "ACTION" -> "行为";
            case "SCHEDULE" -> "行为调度";
            default -> resourceType;
        };
    }

    private String operationName(String operation) {
        if (operation == null) {
            return null;
        }
        return switch (operation) {
            case "READ" -> "读";
            case "WRITE" -> "写";
            default -> operation;
        };
    }

    private PermissionVO toPermissionVO(SysPermission permission) {
        return PermissionVO.builder()
                .id(permission.getId())
                .permissionCode(permission.getPermissionCode())
                .permissionName(permission.getPermissionName())
                .resourceType(permission.getResourceType())
                .operation(permission.getOperation())
                .exclusiveGroup(permission.getExclusiveGroup())
                .requiredPermissionCodes(permission.getRequiredPermissionCodes())
                .sortOrder(permission.getSortOrder())
                .build();
    }
}
