package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.dto.JwtDTO;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.enums.UserTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserPasswordParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.UserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.UserLoginParam;
import com.aircas.ptr.foundry.ontology.model.param.UserSpaceRoleParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.model.vo.AdminUserVO;
import com.aircas.ptr.foundry.ontology.model.vo.UserAssignableRoleVO;
import com.aircas.ptr.foundry.ontology.model.vo.UserSpaceRoleVO;
import com.aircas.ptr.foundry.ontology.model.vo.SpaceLoginPermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.UserLoginDataVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.RoleService;
import com.aircas.ptr.foundry.ontology.service.UserService;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final UserSpaceRoleMapper userSpaceRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final OntologySpaceMapper ontologySpaceMapper;
    private final JwtUtil jwtUtil;
    private final AuthorizationService authorizationService;
    private final RoleService roleService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public JwtDTO login(UserLoginParam param) {
        var user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, param.getUsername()));
        PreconditionUtils.checkArgument(user != null, "用户名或密码错误", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        PreconditionUtils.checkArgument(!UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType()),
                "OpenAPI 用户不能使用账号密码登录", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        PreconditionUtils.checkArgument(user.getPassword() != null
                        && passwordEncoder.matches(param.getPassword(), user.getPassword()),
                "用户名或密码错误", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);

        var userContext = UserContextDTO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .openApi(false)
                .build();
        return jwtUtil.generateTokens(userContext, user);
    }

    @Override
    public UserLoginDataVO loginData(String username) {
        var user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.UNAUTHORIZED);

        List<UserSpaceRole> bindings = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, user.getId())
                .orderByAsc(UserSpaceRole::getId));
        Map<Long, SysRole> roles = bindings.stream()
                .map(UserSpaceRole::getRoleId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .map(sysRoleMapper::selectById)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toMap(SysRole::getId, role -> role));

        boolean platformAdmin = bindings.stream()
                .map(binding -> roles.get(binding.getRoleId()))
                .anyMatch(role -> role != null
                        && AuthorizationService.ROLE_PLATFORM_ADMIN.equalsIgnoreCase(role.getRoleCode()));
        if (platformAdmin) {
            return UserLoginDataVO.builder()
                    .picture(user.getPicture())
                    .role(AuthorizationService.ROLE_PLATFORM_ADMIN)
                    .spacePermissions(List.of())
                    .build();
        }

        Map<Integer, SpaceLoginPermissionVO> permissionBySpace = new LinkedHashMap<>();
        Set<Integer> spaceAdminIds = new LinkedHashSet<>();
        for (UserSpaceRole binding : bindings) {
            if (binding.getSpaceId() == null) {
                continue;
            }
            SysRole role = roles.get(binding.getRoleId());
            String roleCode = role == null ? null : role.getRoleCode();
            boolean spaceAdmin = AuthorizationService.ROLE_SPACE_ADMIN.equalsIgnoreCase(roleCode);
            permissionBySpace.put(binding.getSpaceId(), SpaceLoginPermissionVO.builder()
                    .spaceId(binding.getSpaceId())
                    .role(roleCode)
                    .permissions(spaceAdmin
                            ? List.of()
                            : List.copyOf(authorizationService.permissionCodesForRole(binding.getRoleId())))
                    .build());
            if (spaceAdmin) {
                spaceAdminIds.add(binding.getSpaceId());
            }
        }

        // 空间管理员对子空间同样拥有空间管理员权限。parent_space_id 支持多级子空间，
        // 因此沿父子关系向下展开，并用空间 ID 去重。
        if (!spaceAdminIds.isEmpty()) {
            List<OntologySpace> childSpaces = ontologySpaceMapper.selectList(new LambdaQueryWrapper<OntologySpace>()
                    .isNotNull(OntologySpace::getParentSpaceId));
            boolean changed;
            do {
                changed = false;
                for (OntologySpace child : childSpaces) {
                    if (child.getId() != null
                            && spaceAdminIds.contains(child.getParentSpaceId())
                            && spaceAdminIds.add(child.getId())) {
                        changed = true;
                    }
                }
            } while (changed);
            spaceAdminIds.forEach(spaceId -> permissionBySpace.put(spaceId,
                    SpaceLoginPermissionVO.builder()
                            .spaceId(spaceId)
                            .role(AuthorizationService.ROLE_SPACE_ADMIN)
                            .permissions(List.of())
                            .build()));
        }

        List<SpaceLoginPermissionVO> spacePermissions = List.copyOf(permissionBySpace.values());
        return UserLoginDataVO.builder()
                .picture(user.getPicture())
                .role(null)
                .spacePermissions(spacePermissions)
                .build();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void create(UserCreateParam param) {
        authorizationService.requireAdmin();
        var existUser = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, param.getUsername()));
        PreconditionUtils.checkIsNull(existUser, "用户名已存在", HttpStatus.CONFLICT);

        var user = User.builder()
                .username(param.getUsername())
                .password(passwordEncoder.encode(param.getPassword()))
                .userType(UserTypeEnum.SYSTEM_USER.getValue())
                .picture(param.getPicture())
                .build();
        userMapper.insert(user);
    }

    @Override
    public List<AdminUserVO> adminList(String username, String userType, Integer spaceId, String roleCode) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        var wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.isNotBlank(username), User::getUsername,
                        username == null ? "" : username.trim())
                .eq(StringUtils.isNotBlank(userType), User::getUserType,
                        userType == null ? "" : userType.trim().toUpperCase())
                .ne(!admin, User::getUserType, UserTypeEnum.OPENAPI_USER.getValue())
                .orderByDesc(User::getId);
        List<User> users = userMapper.selectList(wrapper);
        Map<Integer, List<UserSpaceRoleVO>> bindings = loadSpaceRoles(users);
        return users.stream()
                .filter(user -> canViewUser(user, bindings.getOrDefault(user.getId(), List.of()), admin, managedSpaces))
                .filter(user -> matchesUserRoleFilters(
                        bindings.getOrDefault(user.getId(), List.of()), spaceId, roleCode,
                        admin, managedSpaces))
                .map(user -> toAdminUserVO(user, bindings.getOrDefault(user.getId(), List.of()), false,
                        admin, managedSpaces))
                .collect(Collectors.toList());
    }

    private boolean matchesUserRoleFilters(List<UserSpaceRoleVO> roles, Integer spaceId, String roleCode,
                                           boolean admin, Set<Integer> managedSpaces) {
        if (spaceId == null && StringUtils.isBlank(roleCode)) {
            return true;
        }
        return roles.stream().anyMatch(role ->
                (admin || managedSpaces.contains(role.getSpaceId()))
                        && (spaceId == null || spaceId.equals(role.getSpaceId()))
                        && (StringUtils.isBlank(roleCode) || (role.getRoleCode() != null
                        && role.getRoleCode().toUpperCase().contains(roleCode.trim().toUpperCase()))));
    }

    @Override
    public AdminUserVO adminDetail(Integer userId) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        User user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        List<UserSpaceRoleVO> bindings = loadSpaceRoles(List.of(user)).getOrDefault(userId, List.of());
        if (!canViewUser(user, bindings, admin, managedSpaces)) {
            denyUserManagement();
        }
        return toAdminUserVO(user, bindings, true, admin, managedSpaces);
    }

    @Override
    public List<UserAssignableRoleVO> assignableRoles(String userType) {
        String normalizedType = userType == null ? "SYSTEM_USER" : userType.trim().toUpperCase();
        boolean openApi = UserTypeEnum.OPENAPI_USER.getValue().equals(normalizedType);
        PreconditionUtils.checkArgument(openApi || UserTypeEnum.SYSTEM_USER.getValue().equals(normalizedType),
                "用户类型只能是 SYSTEM_USER 或 OPENAPI_USER", HttpStatus.BAD_REQUEST);
        if (openApi) {
            authorizationService.requireAdmin();
        }
        String roleType = openApi ? "OPENAPI" : "USER";
        // 兼容旧接口；与 /admin/roles 共用同一套可选角色授权规则。
        return roleService.list(roleType, null, null).stream()
                .map(role -> new UserAssignableRoleVO(role.getRoleCode(), role.getRoleName(), role.getRoleType()))
                .toList();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public AdminUserVO adminCreate(AdminUserCreateParam param) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        String userType = param.getUserType() == null || param.getUserType().isBlank()
                ? UserTypeEnum.SYSTEM_USER.getValue()
                : param.getUserType().trim().toUpperCase();
        PreconditionUtils.checkArgument(UserTypeEnum.SYSTEM_USER.getValue().equals(userType)
                        || UserTypeEnum.OPENAPI_USER.getValue().equals(userType),
                "用户类型只能是 SYSTEM_USER 或 OPENAPI_USER", HttpStatus.BAD_REQUEST);
        boolean openApi = UserTypeEnum.OPENAPI_USER.getValue().equals(userType);
        PreconditionUtils.checkArgument(!openApi || admin,
                "只有平台管理员可以创建 OpenAPI 用户", HttpStatus.FORBIDDEN);
        String username = param.getUsername();
        if (openApi && StringUtils.isBlank(username)) {
            username = generateOpenApiUsername();
        } else {
            PreconditionUtils.checkArgument(StringUtils.isNotBlank(username),
                    "系统用户必须设置用户名", HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(!"admin".equalsIgnoreCase(username.trim()),
                    "admin 是保留用户名", HttpStatus.BAD_REQUEST);
            var existUser = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, username));
            PreconditionUtils.checkIsNull(existUser, "用户名已存在", HttpStatus.CONFLICT);
        }
        if (!openApi) {
            PreconditionUtils.checkArgument(param.getPassword() != null && !param.getPassword().isBlank(),
                    "系统用户必须设置密码", HttpStatus.BAD_REQUEST);
        }
        String openapiKey = openApi ? generateOpenApiKey() : null;
        User user = User.builder()
                .username(username)
                .password(openApi ? null : passwordEncoder.encode(param.getPassword()))
                .userType(userType)
                .openapiKey(openapiKey)
                .picture(param.getPicture())
                .build();
        userMapper.insert(user);
        assignSpaceRoles(user, param.getSpaceRoles(), currentUserId(), admin, managedSpaces);
        List<UserSpaceRoleVO> spaceRoles = loadSpaceRoles(List.of(user)).getOrDefault(user.getId(), List.of());
        return toAdminUserVO(user, spaceRoles, true, admin, managedSpaces);
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void adminUpdate(Integer userId, AdminUserUpdateParam param) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        var user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        List<UserSpaceRoleVO> bindings = loadSpaceRoles(List.of(user)).getOrDefault(userId, List.of());
        if (!canEditUser(user, bindings, admin, managedSpaces)) {
            denyUserManagement();
        }
        // 头像是用户的全局字段：跨空间用户只能由平台管理员修改。
        // 编辑表单可能回传未变化的头像，不能因此拒绝本空间角色修改。
        if (!admin && param.getPicture() != null
                && !Objects.equals(param.getPicture(), user.getPicture())
                && bindings.stream().anyMatch(role -> !managedSpaces.contains(role.getSpaceId()))) {
            denyUserManagement();
        }
        if (param.getPicture() != null) {
            user.setPicture(param.getPicture());
        }
        if (param.getSpaceRoles() != null) {
            boolean wasAdmin = admin && hasPlatformAdmin(userId);
            boolean willBeAdmin = param.getSpaceRoles().stream().anyMatch(item -> item != null
                    && AuthorizationService.ROLE_PLATFORM_ADMIN.equalsIgnoreCase(
                    item.getRoleCode() == null ? null : item.getRoleCode().trim()));
            if (wasAdmin && !willBeAdmin) {
                PreconditionUtils.checkArgument(countPlatformAdminsExcluding(userId) > 0,
                        "不能移除最后一个平台管理员", HttpStatus.BAD_REQUEST);
            }
            userSpaceRoleMapper.delete(new LambdaQueryWrapper<UserSpaceRole>()
                    .eq(UserSpaceRole::getUserId, userId)
                    .in(!admin, UserSpaceRole::getSpaceId, managedSpaces));
            assignSpaceRoles(user, param.getSpaceRoles(), currentUserId(), admin, managedSpaces);
        }
        userMapper.updateById(user);
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void adminDelete(Integer userId) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        var user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        List<UserSpaceRoleVO> bindings = loadSpaceRoles(List.of(user)).getOrDefault(userId, List.of());
        if (!canDeleteUser(user, bindings, admin, managedSpaces)) {
            denyUserManagement();
        }
        if (hasPlatformAdmin(userId)) {
            PreconditionUtils.checkArgument(countPlatformAdminsExcluding(userId) > 0,
                    "不能删除最后一个平台管理员", HttpStatus.BAD_REQUEST);
        }
        userSpaceRoleMapper.delete(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, userId));
        userMapper.deleteById(userId);
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void resetPassword(Integer userId, AdminUserPasswordParam param) {
        boolean admin = authorizationService.isAdmin();
        Set<Integer> managedSpaces = managedSpacesForOperator(admin);
        var user = userMapper.selectById(userId);
        PreconditionUtils.checkNotNull(user, "用户不存在", HttpStatus.NOT_FOUND);
        List<UserSpaceRoleVO> bindings = loadSpaceRoles(List.of(user)).getOrDefault(userId, List.of());
        if (!canEditUser(user, bindings, admin, managedSpaces)) {
            denyUserManagement();
        }
        PreconditionUtils.checkArgument(!UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType()),
                "OpenAPI 用户无需设置密码", HttpStatus.BAD_REQUEST);
        updatePassword(user.getId(), param.getPassword(), null);
    }

    @Override
    public void changeOwnPassword(String oldPassword, String newPassword) {
        User user = authorizationService.currentUser();
        PreconditionUtils.checkArgument(!UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType()),
                "OpenAPI 用户没有登录密码", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(passwordEncoder.matches(oldPassword, user.getPassword()),
                "原密码错误", HttpStatus.BAD_REQUEST);
        updatePassword(user.getId(), newPassword, user.getPassword());
    }

    /** 修改密码哈希后，旧令牌携带的凭证校验值便与当前用户不一致。 */
    private void updatePassword(Integer userId, String newPassword, String expectedPassword) {
        int updated = userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .eq(expectedPassword != null, User::getPassword, expectedPassword)
                .set(User::getPassword, passwordEncoder.encode(newPassword))
                .set(User::getUpdateTime, new Date()));
        PreconditionUtils.checkArgument(updated == 1, "用户密码已变化，请重试", HttpStatus.CONFLICT);
    }

    private void assignSpaceRoles(User user, List<UserSpaceRoleParam> assignments, Integer grantedBy,
                                  boolean admin, Set<Integer> managedSpaces) {
        if (assignments == null || assignments.isEmpty()) {
            return;
        }
        boolean openApi = UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType());
        PreconditionUtils.checkArgument(admin || !openApi,
                "只有平台管理员可以管理 OpenAPI 用户", HttpStatus.FORBIDDEN);
        Set<Integer> assignedSpaces = new HashSet<>();
        boolean platformAdminAssigned = false;
        for (UserSpaceRoleParam assignment : assignments) {
            PreconditionUtils.checkArgument(assignment != null && assignment.getRoleCode() != null
                            && !assignment.getRoleCode().isBlank(),
                    "角色不能为空", HttpStatus.BAD_REQUEST);
            String roleCode = assignment.getRoleCode().trim().toUpperCase();
            if (!admin) {
                PreconditionUtils.checkArgument(AuthorizationService.ROLE_SPACE_VIEWER.equals(roleCode)
                                || AuthorizationService.ROLE_SPACE_EDITOR.equals(roleCode),
                        "空间管理员只能添加空间读或空间写角色", HttpStatus.FORBIDDEN);
                PreconditionUtils.checkArgument(assignment.getSpaceId() != null
                                && managedSpaces.contains(assignment.getSpaceId()),
                        "只能选择自己管理的空间", HttpStatus.FORBIDDEN);
            }
            SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleCode, roleCode)
                    .last("limit 1"));
            PreconditionUtils.checkArgument(role != null, "角色不存在: " + roleCode, HttpStatus.BAD_REQUEST);
            String expectedRoleType = openApi ? "OPENAPI" : "USER";
            PreconditionUtils.checkArgument(expectedRoleType.equals(role.getRoleType()),
                    "用户类型与角色类型不匹配", HttpStatus.BAD_REQUEST);
            if (AuthorizationService.ROLE_PLATFORM_ADMIN.equals(role.getRoleCode())) {
                PreconditionUtils.checkArgument(!platformAdminAssigned, "平台管理员只能绑定一次", HttpStatus.BAD_REQUEST);
                platformAdminAssigned = true;
                userSpaceRoleMapper.insert(UserSpaceRole.builder()
                        .userId(user.getId())
                        .spaceId(null)
                        .roleId(role.getId())
                        .grantedBy(grantedBy)
                        .build());
                continue;
            }
            PreconditionUtils.checkArgument(assignment.getSpaceId() != null,
                    "空间不能为空: " + roleCode, HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(assignedSpaces.add(assignment.getSpaceId()),
                    "同一用户在同一空间只能绑定一个角色", HttpStatus.BAD_REQUEST);
            OntologySpace space = ontologySpaceMapper.selectById(assignment.getSpaceId());
            PreconditionUtils.checkArgument(space != null, "空间不存在: " + assignment.getSpaceId(),
                    HttpStatus.BAD_REQUEST);
            userSpaceRoleMapper.insert(UserSpaceRole.builder()
                    .userId(user.getId())
                    .spaceId(space.getId())
                    .roleId(role.getId())
                    .grantedBy(grantedBy)
                    .build());
        }
    }

    private boolean hasPlatformAdmin(Integer userId) {
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, AuthorizationService.ROLE_PLATFORM_ADMIN)
                .last("limit 1"));
        if (role == null) {
            return false;
        }
        return userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, userId)
                .eq(UserSpaceRole::getRoleId, role.getId())) > 0;
    }

    private long countPlatformAdminsExcluding(Integer userId) {
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, AuthorizationService.ROLE_PLATFORM_ADMIN)
                .last("limit 1"));
        if (role == null) {
            return 0;
        }
        return userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getRoleId, role.getId())
                .ne(userId != null, UserSpaceRole::getUserId, userId));
    }

    private String generateOpenApiKey() {
        for (int i = 0; i < 5; i++) {
            byte[] bytes = new byte[24];
            secureRandom.nextBytes(bytes);
            StringBuilder key = new StringBuilder("fk_");
            for (byte b : bytes) {
                key.append(String.format("%02x", b));
            }
            String value = key.toString();
            boolean exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getOpenapiKey, value)) > 0;
            if (!exists) {
                return value;
            }
        }
        throw new BusinessException("生成 OpenAPI Key 失败", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String generateOpenApiUsername() {
        for (int i = 0; i < 5; i++) {
            byte[] bytes = new byte[6];
            secureRandom.nextBytes(bytes);
            StringBuilder name = new StringBuilder("openapi_");
            for (byte b : bytes) {
                name.append(String.format("%02x", b));
            }
            String value = name.toString();
            boolean exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, value)) > 0;
            if (!exists) {
                return value;
            }
        }
        throw new BusinessException("生成 OpenAPI 用户名失败", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private Integer currentUserId() {
        var context = UserContextHolder.get();
        return context == null ? null : context.getUserId();
    }

    private Map<Integer, List<UserSpaceRoleVO>> loadSpaceRoles(List<User> users) {
        if (users == null || users.isEmpty()) {
            return Map.of();
        }
        List<Integer> userIds = users.stream().map(User::getId).filter(java.util.Objects::nonNull).toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        List<UserSpaceRole> relations = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                .in(UserSpaceRole::getUserId, userIds)
                .orderByAsc(UserSpaceRole::getId));
        if (relations.isEmpty()) {
            return Map.of();
        }
        List<Long> roleIds = relations.stream().map(UserSpaceRole::getRoleId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, SysRole> roles = roleIds.isEmpty() ? Map.of() : sysRoleMapper.selectBatchIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, r -> r));
        List<Integer> spaceIds = relations.stream().map(UserSpaceRole::getSpaceId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Integer, OntologySpace> spaces = spaceIds.isEmpty() ? Map.of() : ontologySpaceMapper.selectBatchIds(spaceIds)
                .stream().collect(Collectors.toMap(OntologySpace::getId, s -> s));
        return relations.stream()
                .collect(Collectors.groupingBy(UserSpaceRole::getUserId, Collectors.mapping(relation -> {
                    SysRole role = roles.get(relation.getRoleId());
                    OntologySpace space = relation.getSpaceId() == null ? null : spaces.get(relation.getSpaceId());
                    return UserSpaceRoleVO.builder()
                            .id(relation.getId())
                            .spaceId(relation.getSpaceId())
                            .spaceDisplayName(space == null ? null : space.getDisplayName())
                            .roleId(relation.getRoleId())
                            .roleCode(role == null ? null : role.getRoleCode())
                            .roleName(role == null ? null : role.getRoleName())
                            .grantedBy(relation.getGrantedBy())
                            .createTime(relation.getCreateTime())
                            .build();
                }, Collectors.toList())));
    }

    private Set<Integer> managedSpacesForOperator(boolean admin) {
        if (admin) {
            return Set.of();
        }
        List<Integer> ids = authorizationService.managedSpaceIds();
        if (ids == null || ids.isEmpty()) {
            denyUserManagement();
        }
        return new HashSet<>(ids);
    }

    private boolean canViewUser(User user, List<UserSpaceRoleVO> roles, boolean admin,
                                Set<Integer> managedSpaces) {
        return admin || (!UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType())
                && roles.stream().anyMatch(role -> managedSpaces.contains(role.getSpaceId())));
    }

    private boolean canEditUser(User user, List<UserSpaceRoleVO> roles, boolean admin,
                                Set<Integer> managedSpaces) {
        if (user.getId().equals(currentUserId()) || "admin".equalsIgnoreCase(user.getUsername())) {
            return false;
        }
        if (admin) {
            return true;
        }
        return canViewUser(user, roles, false, managedSpaces)
                && roles.stream().noneMatch(role -> AuthorizationService.ROLE_SPACE_ADMIN.equals(role.getRoleCode())
                        || AuthorizationService.ROLE_PLATFORM_ADMIN.equals(role.getRoleCode()));
    }

    private boolean canDeleteUser(User user, List<UserSpaceRoleVO> roles, boolean admin,
                                  Set<Integer> managedSpaces) {
        if (!canEditUser(user, roles, admin, managedSpaces)) {
            return false;
        }
        return admin || (roles.size() == 1 && managedSpaces.contains(roles.get(0).getSpaceId()));
    }

    private void denyUserManagement() {
        throw new BusinessException("无权管理该用户", ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
    }

    private AdminUserVO toAdminUserVO(User user, List<UserSpaceRoleVO> spaceRoles, boolean includeKey,
                                       boolean admin, Set<Integer> managedSpaces) {
        return AdminUserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .userType(user.getUserType())
                .openapiKey(includeKey ? user.getOpenapiKey() : null)
                .editable(canEditUser(user, spaceRoles, admin, managedSpaces))
                .deletable(canDeleteUser(user, spaceRoles, admin, managedSpaces))
                .picture(user.getPicture())
                .spaceRoles(admin ? spaceRoles : spaceRoles.stream()
                        .filter(role -> managedSpaces.contains(role.getSpaceId())).toList())
                .createTime(user.getCreateTime())
                .updateTime(user.getUpdateTime())
                .build();
    }
}
