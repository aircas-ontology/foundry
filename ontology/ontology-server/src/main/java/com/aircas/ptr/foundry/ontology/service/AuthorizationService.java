package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.OntologyLogContext;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
import com.aircas.ptr.foundry.ontology.model.po.DatasourceConnection;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.FunctionContainerInstance;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.po.OntologyCategory;
import com.aircas.ptr.foundry.ontology.model.po.OntologyGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLemma;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkCategory;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.PropertyCategory;
import com.aircas.ptr.foundry.ontology.model.po.SysPermission;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.SysRolePermission;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.ActionHandleRuleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.ActionHandleTaskMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.DatasourceConnectionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.FunctionContainerInstanceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.FunctionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyCategoryMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLemmaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkCategoryMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyPropertyMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.PropertyCategoryMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysPermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRolePermissionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.aircas.ptr.foundry.ontology.utils.RequestPathUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.beans.Introspector;
import java.lang.reflect.Array;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 统一的用户、平台管理员、空间管理员和空间资源权限判断入口。 */
@Service
@RequiredArgsConstructor
public class AuthorizationService {

    public static final String ROLE_PLATFORM_ADMIN = "PLATFORM_ADMIN";
    public static final String ROLE_SPACE_ADMIN = "SPACE_ADMIN";
    public static final String ROLE_SPACE_VIEWER = "SPACE_VIEWER";
    public static final String ROLE_SPACE_EDITOR = "SPACE_EDITOR";
    public static final String ROLE_NO_PERMISSION = "NO_PERMISSION";
    public static final String ROLE_SPACE_ALL_READ = "SPACE_ALL_READ";
    public static final String ROLE_SPACE_ALL_WRITE = "SPACE_ALL_WRITE";

    private final UserMapper userMapper;
    private final UserSpaceRoleMapper userSpaceRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final OntologySpaceMapper spaceMapper;

    private final OntologyMetaMapper ontologyMetaMapper;
    private final OntologyPropertyMapper ontologyPropertyMapper;
    private final OntologyLinkGroupMapper ontologyLinkGroupMapper;
    private final FunctionMapper functionMapper;
    private final OntologyActionMapper ontologyActionMapper;
    private final ActionHandleTaskMapper actionHandleTaskMapper;
    private final ActionHandleRuleMapper actionHandleRuleMapper;
    private final OntologyLemmaMapper ontologyLemmaMapper;
    private final OntologyGroupMapper ontologyGroupMapper;
    private final DatasourceConnectionMapper datasourceConnectionMapper;
    private final FunctionContainerInstanceMapper functionContainerInstanceMapper;
    private final OntologyCategoryMapper ontologyCategoryMapper;
    private final PropertyCategoryMapper propertyCategoryMapper;
    private final OntologyLinkCategoryMapper ontologyLinkCategoryMapper;

    public enum ResourceType {
        SPACE, OBJECT, RELATION, FUNCTION, ACTION, SCHEDULE
    }

    public enum Operation {
        READ, WRITE, AUTO
    }

    public User currentUser() {
        var context = UserContextHolder.get();
        if (context == null || context.getUserId() == null) {
            throw new BusinessException("未登录", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
        var user = userMapper.selectById(context.getUserId());
        if (user == null) {
            throw new BusinessException("用户不存在", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
        return user;
    }

    public boolean isAdmin() {
        if (isOpenApiKeyRequest()) {
            return false;
        }
        return isAdmin(currentUser().getId());
    }

    public boolean isAdmin(Integer userId) {
        if (userId == null) {
            return false;
        }
        SysRole role = findRoleByCode(ROLE_PLATFORM_ADMIN);
        if (role == null) {
            return false;
        }
        return userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, userId)
                .eq(UserSpaceRole::getRoleId, role.getId())) > 0;
    }

    public void requireAdmin() {
        OntologyLogContext.markAdminWrite();
        if (!isAdmin()) {
            deny("只有平台管理员可以执行此操作");
        }
    }

    /** 返回当前操作人在指定空间中的角色，供操作日志保存快照。 */
    public String currentOperatorRole(Integer spaceId) {
        var context = UserContextHolder.get();
        if (context == null || context.getUserId() == null) {
            return null;
        }
        if (Boolean.TRUE.equals(context.getOpenApi())) {
            return "OPENAPI_USER";
        }
        if (isAdmin(context.getUserId())) {
            return ROLE_PLATFORM_ADMIN;
        }
        SysRole role = getSpaceRole(spaceId, context.getUserId());
        return role == null ? null : role.getRoleCode();
    }

    public SysRole getSpaceRole(Integer spaceId, Integer userId) {
        if (spaceId == null || userId == null) {
            return null;
        }
        UserSpaceRole binding = userSpaceRoleMapper.selectOne(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getSpaceId, spaceId)
                .eq(UserSpaceRole::getUserId, userId)
                .orderByAsc(UserSpaceRole::getId)
                .last("limit 1"));
        return binding == null ? null : sysRoleMapper.selectById(binding.getRoleId());
    }

    /** 返回用户在指定空间拥有的全部权限编码（含直接绑定角色上的权限）。 */
    public Set<String> getPermissionCodes(Integer spaceId, Integer userId) {
        if (spaceId == null || userId == null) {
            return Set.of();
        }
        List<UserSpaceRole> bindings = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getSpaceId, spaceId)
                .eq(UserSpaceRole::getUserId, userId));
        return permissionCodesForRoles(bindings.stream().map(UserSpaceRole::getRoleId).toList());
    }

    public Set<String> permissionCodesForRole(Long roleId) {
        return permissionCodesForRoles(roleId == null ? List.of() : List.of(roleId));
    }

    public Set<String> permissionCodesForRoles(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Set.of();
        }
        List<Long> distinctRoleIds = roleIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (distinctRoleIds.isEmpty()) {
            return Set.of();
        }
        List<SysRolePermission> rolePermissions = sysRolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, distinctRoleIds));
        if (rolePermissions.isEmpty()) {
            return Set.of();
        }
        List<Long> permissionIds = rolePermissions.stream().map(SysRolePermission::getPermissionId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (permissionIds.isEmpty()) {
            return Set.of();
        }
        return sysPermissionMapper.selectBatchIds(permissionIds).stream()
                .map(SysPermission::getPermissionCode)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    public void requireSpaceManager(Integer spaceId) {
        requireExistingSpace(spaceId);
        if (isOpenApiKeyRequest()) {
            deny("OpenAPI Key 不能管理空间成员权限");
        }
        List<Integer> managedIds = managedSpaceIds();
        if (managedIds == null) {
            return;
        }
        if (!managedIds.contains(spaceId)) {
            deny("只有平台管理员或空间管理员可以管理空间权限");
        }
    }

    /** 需要平台管理员或至少管理一个空间的空间管理员。 */
    public void requireSpaceManager() {
        if (isOpenApiKeyRequest()) {
            deny("OpenAPI Key 不能执行空间导入导出");
        }
        List<Integer> managedIds = managedSpaceIds();
        if (managedIds != null && managedIds.isEmpty()) {
            deny("只有平台管理员或空间管理员可以执行空间导入导出");
        }
    }

    public void requireSpacePermission(Integer spaceId, ResourceType resourceType, Operation operation) {
        if (operation == Operation.WRITE) {
            OntologyLogContext.markWrite(resourceType, spaceId);
        }
        requireExistingSpace(spaceId);
        User user = currentUser();
        if (!isOpenApiKeyRequest() && isAdmin(user.getId())) {
            return;
        }
        Set<String> codes = getPermissionCodes(spaceId, user.getId());
        if (codes.isEmpty()) {
            deny("无权访问指定空间");
        }
        String suffix = operation == Operation.READ ? "_READ" : "_WRITE";
        String requiredCode = resourceType.name() + suffix;
        if (operation == Operation.READ) {
            if (!codes.contains(requiredCode) && !codes.contains(resourceType.name() + "_WRITE")) {
                deny("无权访问指定空间资源");
            }
            return;
        }
        if (!codes.contains(requiredCode)) {
            deny("无权访问指定空间资源");
        }
    }

    /**
     * 根据请求中的资源标识反查资源所属空间。
     * 供权限切面在请求未显式携带 spaceId 时确定授权目标；无法确认时返回空集合，由调用方拒绝访问。
     */
    public Set<Integer> resolveResourceSpaceIds(ResourceType resourceType, HttpServletRequest request,
                                                Object[] args, Map<String, List<String>> namedArguments) {
        if (resourceType == null || resourceType == ResourceType.SPACE) {
            return Set.of();
        }
        return resolveResourceSpaceIds(resourceType, request, args, namedArguments, null).spaceIds();
    }

    public void requireResourceBelongsToSpace(Integer spaceId, ResourceType resourceType,
                                              HttpServletRequest request, Object[] args,
                                              Map<String, List<String>> namedArguments) {
        if (spaceId == null || resourceType == ResourceType.SPACE) {
            return;
        }
        if (isAdmin()) {
            return;
        }
        ResourceResolution resolution = resolveResourceSpaceIds(resourceType, request, args, namedArguments, spaceId);
        if (!resolution.hasIdentifier()) {
            return;
        }
        if (resolution.spaceIds().isEmpty() || resolution.spaceIds().stream().anyMatch(id -> !spaceId.equals(id))) {
            deny("请求资源不属于指定空间");
        }
    }

    private ResourceResolution resolveResourceSpaceIds(ResourceType resourceType, HttpServletRequest request,
                                                       Object[] args, Map<String, List<String>> namedArguments,
                                                       Integer requiredSpaceId) {
        return switch (resourceType) {
            case OBJECT -> resolveObjectSpaceIds(request, args, namedArguments);
            case RELATION -> resolveRelationSpaceIds(request, args, namedArguments);
            case FUNCTION -> resolveFunctionSpaceIds(request, args, namedArguments, requiredSpaceId);
            case ACTION -> resolveActionSpaceIds(request, args, namedArguments, requiredSpaceId);
            case SCHEDULE -> resolveScheduleSpaceIds(request, args, namedArguments);
            case SPACE -> ResourceResolution.empty();
        };
    }

    private ResourceResolution resolveObjectSpaceIds(HttpServletRequest request, Object[] args,
                                                     Map<String, List<String>> namedArguments) {
        Set<Integer> spaceIds = new LinkedHashSet<>();
        Set<String> identifiers = readStringProperties(request, args, namedArguments,
                "ontologyUniqueIdentifier", "ontologyIdentifier", "uniqueIdentifier",
                "uniqueIdentifiers", "ontologyIdentifiers", "propertyUniqueIdentifier",
                "ontologyUniqueIdentifierFrom", "ontologyUniqueIdentifierTo",
                "fromOntologyUniqueIdentifier", "toOntologyUniqueIdentifier",
                "objectUniqueIdentifier");
        boolean hasIdentifier = !identifiers.isEmpty();
        for (String rawIdentifier : identifiers) {
            for (String identifier : splitIdentifiers(rawIdentifier)) {
                addIdentifierSpace(spaceIds, identifier);
            }
        }

        String uri = RequestPathUtil.currentPath(request);
        Long metaId = numericPathId(uri, "/meta/");
        if (metaId != null) {
            var meta = ontologyMetaMapper.selectById(metaId);
            if (meta != null && meta.getOntologySpaceId() != null) {
                spaceIds.add(meta.getOntologySpaceId());
            }
            hasIdentifier = true;
        }
        if (uri.startsWith("/property/") && uri.indexOf('/', "/property/".length()) < 0) {
            String propertyIdentifier = lastPathSegment(uri);
            if (propertyIdentifier != null && !propertyIdentifier.isBlank()
                    && !Set.of("info", "detail", "visibility", "category", "metadata_schema",
                    "storage_group", "by_category", "query_list", "batch", "auto_bind_datasource",
                    "notify_build_pipeline", "tree", "list").contains(propertyIdentifier)) {
                addPropertySpace(spaceIds, propertyIdentifier);
                hasIdentifier = true;
            }
        }
        Set<String> propertyIdentifiers = readStringProperties(request, args, namedArguments,
                "propertyUniqueIdentifier");
        for (String identifier : propertyIdentifiers) {
            addPropertySpace(spaceIds, identifier);
        }
        hasIdentifier = hasIdentifier || !propertyIdentifiers.isEmpty();

        Long lemmaId = numericPathId(uri, "/lemma/");
        if (lemmaId != null) {
            addLemmaSpace(spaceIds, lemmaId.intValue());
            hasIdentifier = true;
        }
        Set<String> lemmaIds = readStringProperties(request, args, namedArguments, "lemmaId");
        for (String lemmaIdValue : lemmaIds) {
            try {
                addLemmaSpace(spaceIds, Integer.valueOf(lemmaIdValue));
            } catch (NumberFormatException ignored) {
                // 非数字标识按已识别处理，无法反查时由切面拒绝访问。
            }
        }
        hasIdentifier = hasIdentifier || !lemmaIds.isEmpty();

        Set<String> groupIds = readStringProperties(request, args, namedArguments, "groupId");
        for (String groupId : groupIds) {
            addGroupSpace(spaceIds, groupId);
        }
        hasIdentifier = hasIdentifier || !groupIds.isEmpty();

        if (uri.contains("/meta/category")) {
            String categoryId = firstValue(readStringProperties(request, args, namedArguments, "categoryId"));
            if (categoryId != null) {
                hasIdentifier = true;
                try {
                    OntologyCategory category = ontologyCategoryMapper.selectById(Integer.valueOf(categoryId));
                    if (category != null && category.getOntologySpaceId() != null) {
                        spaceIds.add(category.getOntologySpaceId());
                    }
                } catch (NumberFormatException ignored) {
                    // 非法分类 ID 无法反查空间。
                }
            }
        }
        if (uri.contains("/property/by_category")) {
            String categoryId = firstValue(readStringProperties(request, args, namedArguments, "categoryId"));
            if (categoryId != null) {
                hasIdentifier = true;
                try {
                    PropertyCategory category = propertyCategoryMapper.selectById(Integer.valueOf(categoryId));
                    if (category != null) {
                        addMetaSpaceByIdentifier(spaceIds, category.getOntologyUniqueIdentifier());
                    }
                } catch (NumberFormatException ignored) {
                    // 非法分类 ID 无法反查空间。
                }
            }
        }
        if (uri.startsWith("/datasource/")) {
            String dataSourceId = firstNonBlank(
                    firstValue(readStringProperties(request, args, namedArguments, "id", "dataSourceId")),
                    lastPathSegment(uri));
            if (dataSourceId == null && request != null) {
                dataSourceId = request.getParameter("id");
            }
            if (dataSourceId == null) {
                dataSourceId = lastPathSegment(uri);
            }
            if (dataSourceId != null) {
                try {
                    var datasource = datasourceConnectionMapper.selectById(Integer.valueOf(dataSourceId));
                    if (datasource != null && datasource.getSpaceId() != null) {
                        spaceIds.add(datasource.getSpaceId());
                    }
                    hasIdentifier = true;
                } catch (NumberFormatException ignored) {
                    // 路由字面量或非法标识不作为数据源 ID。
                }
            }
        }
        if (uri.startsWith("/function/container/")) {
            Set<String> containerKeys = readStringProperties(request, args, namedArguments, "containerKey");
            for (String key : containerKeys) {
                var instance = functionContainerInstanceMapper.selectOne(new LambdaQueryWrapper<FunctionContainerInstance>()
                        .eq(FunctionContainerInstance::getContainerKey, key));
                if (instance != null && instance.getOntologySpaceId() != null) {
                    spaceIds.add(instance.getOntologySpaceId());
                }
            }
            hasIdentifier = hasIdentifier || !containerKeys.isEmpty();
        }
        return new ResourceResolution(hasIdentifier, spaceIds);
    }

    private void addIdentifierSpace(Set<Integer> spaceIds, String identifier) {
        OntologyMeta meta = ontologyMetaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier));
        if (meta == null) {
            meta = findMetaByPropertyIdentifier(identifier);
        }
        addMetaSpace(spaceIds, meta);
    }

    private void addPropertySpace(Set<Integer> spaceIds, String identifier) {
        for (String propertyIdentifier : splitIdentifiers(identifier)) {
            addMetaSpace(spaceIds, findMetaByPropertyIdentifier(propertyIdentifier));
        }
    }

    private OntologyMeta findMetaByPropertyIdentifier(String identifier) {
        var property = ontologyPropertyMapper.selectOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, identifier));
        if (property == null) {
            return null;
        }
        return ontologyMetaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, property.getOntologyUniqueIdentifier()));
    }

    private void addLemmaSpace(Set<Integer> spaceIds, Integer lemmaId) {
        if (lemmaId == null) {
            return;
        }
        var lemma = ontologyLemmaMapper.selectById(lemmaId);
        if (lemma != null) {
            addMetaSpaceByIdentifier(spaceIds, lemma.getOntologyUniqueIdentifier());
        }
    }

    private void addGroupSpace(Set<Integer> spaceIds, String groupId) {
        var group = ontologyGroupMapper.selectOne(new LambdaQueryWrapper<OntologyGroup>()
                .eq(OntologyGroup::getGroupId, groupId));
        if (group != null && group.getOntologySpaceId() != null) {
            spaceIds.add(group.getOntologySpaceId());
        }
    }

    private void addMetaSpaceByIdentifier(Set<Integer> spaceIds, String identifier) {
        for (String value : splitIdentifiers(identifier)) {
            addIdentifierSpace(spaceIds, value);
        }
    }

    private void addMetaSpace(Set<Integer> spaceIds, OntologyMeta meta) {
        if (meta != null && meta.getOntologySpaceId() != null) {
            spaceIds.add(meta.getOntologySpaceId());
        }
    }

    private ResourceResolution resolveRelationSpaceIds(HttpServletRequest request, Object[] args,
                                                       Map<String, List<String>> namedArguments) {
        Set<String> identifiers = readStringProperties(request, args, namedArguments,
                "linkUniqIdentifier", "linkUniqueIdentifier", "uniqueIdentifier");
        Set<Integer> spaceIds = new LinkedHashSet<>();
        for (String rawIdentifier : identifiers) {
            for (String identifier : splitIdentifiers(rawIdentifier)) {
                var link = ontologyLinkGroupMapper.selectOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                        .eq(OntologyLinkGroup::getUniqueIdentifier, identifier));
                if (link != null && link.getOntologySpaceId() != null) {
                    spaceIds.add(link.getOntologySpaceId());
                }
            }
        }
        ResourceResolution objectResolution = resolveObjectSpaceIds(request, args, namedArguments);
        spaceIds.addAll(objectResolution.spaceIds());
        boolean hasIdentifier = !identifiers.isEmpty() || objectResolution.hasIdentifier();
        String uri = RequestPathUtil.currentPath(request);
        if (uri.contains("/link/by_category")) {
            String categoryId = firstValue(readStringProperties(request, args, namedArguments, "categoryId"));
            if (categoryId != null) {
                hasIdentifier = true;
                try {
                    OntologyLinkCategory category = ontologyLinkCategoryMapper.selectById(Integer.valueOf(categoryId));
                    if (category != null && category.getOntologySpaceId() != null) {
                        spaceIds.add(category.getOntologySpaceId());
                    }
                } catch (NumberFormatException ignored) {
                    // 非法分类 ID 无法反查空间。
                }
            }
        }
        return new ResourceResolution(hasIdentifier, spaceIds);
    }

    private ResourceResolution resolveFunctionSpaceIds(HttpServletRequest request, Object[] args,
                                                       Map<String, List<String>> namedArguments,
                                                       Integer requiredSpaceId) {
        Set<String> apis = readStringProperties(request, args, namedArguments, "functionApi", "api");
        Set<Integer> spaceIds = new LinkedHashSet<>();
        for (String api : apis) {
            var wrapper = new LambdaQueryWrapper<Function>().eq(Function::getApi, api);
            if (requiredSpaceId != null) {
                wrapper.eq(Function::getOntologySpaceId, requiredSpaceId);
            }
            functionMapper.selectList(wrapper).forEach(function -> {
                if (function.getOntologySpaceId() != null) {
                    spaceIds.add(function.getOntologySpaceId());
                }
            });
        }
        return new ResourceResolution(!apis.isEmpty(), spaceIds);
    }

    private ResourceResolution resolveActionSpaceIds(HttpServletRequest request, Object[] args,
                                                     Map<String, List<String>> namedArguments,
                                                     Integer requiredSpaceId) {
        Set<String> apis = readStringProperties(request, args, namedArguments, "actionApi", "api");
        ResourceResolution objectResolution = resolveObjectSpaceIds(request, args, namedArguments);
        Set<Integer> filterSpaces = new LinkedHashSet<>();
        if (requiredSpaceId != null) {
            filterSpaces.add(requiredSpaceId);
        } else if (!objectResolution.spaceIds().isEmpty()) {
            filterSpaces.addAll(objectResolution.spaceIds());
        }
        Set<Integer> spaceIds = new LinkedHashSet<>();
        for (String api : apis) {
            var wrapper = new LambdaQueryWrapper<OntologyAction>().eq(OntologyAction::getApi, api);
            if (!filterSpaces.isEmpty()) {
                wrapper.in(OntologyAction::getOntologySpaceId, filterSpaces);
            }
            ontologyActionMapper.selectList(wrapper).forEach(action -> {
                if (action.getOntologySpaceId() != null) {
                    spaceIds.add(action.getOntologySpaceId());
                }
            });
        }
        if (apis.isEmpty() || requiredSpaceId != null) {
            spaceIds.addAll(objectResolution.spaceIds());
        }
        return new ResourceResolution(!apis.isEmpty() || objectResolution.hasIdentifier(), spaceIds);
    }

    private ResourceResolution resolveScheduleSpaceIds(HttpServletRequest request, Object[] args,
                                                       Map<String, List<String>> namedArguments) {
        String pathId = lastPathSegment(RequestPathUtil.currentPath(request));
        if (pathId != null) {
            try {
                Long.valueOf(pathId);
            } catch (NumberFormatException ignored) {
                pathId = null;
            }
        }
        String idValue = firstNonBlank(
                firstValue(readStringProperties(request, args, namedArguments, "id")), pathId);
        if (idValue == null) {
            return ResourceResolution.empty();
        }
        String typeValue = firstValue(readStringProperties(request, args, namedArguments, "type"));
        try {
            Long id = Long.valueOf(idValue);
            Set<Integer> spaceIds = new LinkedHashSet<>();
            String type = typeValue == null ? null : typeValue.toUpperCase(java.util.Locale.ROOT);
            if (type == null || "TASK".equals(type)) {
                var task = actionHandleTaskMapper.selectById(id);
                if (task != null && task.getOntologySpaceId() != null) {
                    spaceIds.add(task.getOntologySpaceId());
                }
            }
            if (type == null || "RULE".equals(type)) {
                var rule = actionHandleRuleMapper.selectById(id);
                if (rule != null && rule.getOntologySpaceId() != null) {
                    spaceIds.add(rule.getOntologySpaceId());
                }
            }
            if ("MANUAL".equals(type)) {
                var action = ontologyActionMapper.selectById(id);
                if (action != null && action.getOntologySpaceId() != null) {
                    spaceIds.add(action.getOntologySpaceId());
                }
            }
            return new ResourceResolution(true, spaceIds);
        } catch (NumberFormatException ignored) {
            return new ResourceResolution(true, Set.of());
        }
    }

    private Set<String> readStringProperties(HttpServletRequest request, Object[] args,
                                             Map<String, List<String>> namedArguments, String... names) {
        Set<String> values = new LinkedHashSet<>();
        if (namedArguments != null) {
            for (String name : names) {
                for (String value : namedArguments.getOrDefault(name, List.of())) {
                    addScalarValues(values, value);
                }
            }
        }
        if (request != null) {
            for (String name : names) {
                addScalarValues(values, request.getParameter(name));
            }
        }
        if (args != null) {
            for (Object arg : args) {
                readStringProperties(arg, values, 0, names);
            }
        }
        return values;
    }

    private void readStringProperties(Object arg, Set<String> values, int depth, String... names) {
        if (arg == null || depth > 4
                || arg instanceof CharSequence || arg instanceof Number
                || arg instanceof Boolean || arg instanceof Enum<?>) {
            return;
        }
        if (arg instanceof Collection<?> collection) {
            collection.forEach(item -> readStringProperties(item, values, depth + 1, names));
            return;
        }
        if (arg instanceof Map<?, ?> map) {
            map.values().forEach(item -> readStringProperties(item, values, depth + 1, names));
            return;
        }
        if (arg.getClass().isArray()) {
            int length = Array.getLength(arg);
            for (int i = 0; i < length; i++) {
                readStringProperties(Array.get(arg, i), values, depth + 1, names);
            }
            return;
        }
        if (!arg.getClass().getName().startsWith("com.aircas.")) {
            return;
        }
        try {
            for (var descriptor : Introspector.getBeanInfo(arg.getClass()).getPropertyDescriptors()) {
                if ("class".equals(descriptor.getName()) || descriptor.getReadMethod() == null) {
                    continue;
                }
                Object propertyValue = descriptor.getReadMethod().invoke(arg);
                if (propertyValue == null) {
                    continue;
                }
                if (matchesName(names, descriptor.getName())) {
                    addScalarValues(values, propertyValue);
                } else if (depth < 4 && isNestedArgument(propertyValue)) {
                    readStringProperties(propertyValue, values, depth + 1, names);
                }
            }
        } catch (Exception ignored) {
            // 参数对象无法读取时不把异常吞成放行，最终由资源标识缺失或空间校验处理。
        }
    }

    private void addScalarValues(Set<String> values, Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof CharSequence string) {
            String text = string.toString();
            if (!text.isBlank()) {
                values.add(text);
            }
            return;
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) {
            values.add(String.valueOf(value));
            return;
        }
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> addScalarValues(values, item));
            return;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                addScalarValues(values, Array.get(value, i));
            }
        }
    }

    private boolean isNestedArgument(Object value) {
        return value instanceof Collection<?> || value instanceof Map<?, ?>
                || (value.getClass().getName().startsWith("com.aircas.") && !(value instanceof Enum<?>));
    }

    private boolean matchesName(String[] names, String name) {
        for (String candidate : names) {
            if (candidate.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private List<String> splitIdentifiers(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return List.of();
        }
        List<String> values = new java.util.ArrayList<>();
        for (String part : identifier.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }

    private String firstValue(Set<String> values) {
        return values == null || values.isEmpty() ? null : values.iterator().next();
    }

    private Long numericPathId(String uri, String prefix) {
        if (uri == null || !uri.startsWith(prefix)) {
            return null;
        }
        String value = lastPathSegment(uri);
        try {
            return value == null ? null : Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String lastPathSegment(String uri) {
        if (uri == null || uri.isBlank()) {
            return null;
        }
        String value = uri.substring(uri.lastIndexOf('/') + 1);
        return value.isBlank() ? null : value;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private record ResourceResolution(boolean hasIdentifier, Set<Integer> spaceIds) {
        private static ResourceResolution empty() {
            return new ResourceResolution(false, Set.of());
        }
    }

    /** 返回当前用户可进入业务空间选择器的空间 ID；平台管理员返回 null 表示全部。 */
    public List<Integer> visibleSpaceIds() {
        User user = currentUser();
        if (isAdmin(user.getId())) {
            return null;
        }
        return userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getUserId, user.getId())
                        .isNotNull(UserSpaceRole::getSpaceId))
                .stream()
                .map(UserSpaceRole::getSpaceId)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }

    /** 返回指定资源可读的空间 ID；平台管理员返回 null 表示全部。写权限同时具有读取能力。 */
    public List<Integer> readableSpaceIds(ResourceType resourceType) {
        User user = currentUser();
        if (!isOpenApiKeyRequest() && isAdmin(user.getId())) {
            return null;
        }
        List<UserSpaceRole> bindings = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, user.getId())
                .isNotNull(UserSpaceRole::getSpaceId));
        if (bindings.isEmpty()) {
            return List.of();
        }
        List<Long> permissionIds = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                        .in(SysPermission::getPermissionCode,
                                resourceType.name() + "_READ", resourceType.name() + "_WRITE"))
                .stream().map(SysPermission::getId).toList();
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        Set<Long> readableRoleIds = sysRolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                        .in(SysRolePermission::getPermissionId, permissionIds))
                .stream().map(SysRolePermission::getRoleId)
                .collect(java.util.stream.Collectors.toSet());
        return bindings.stream()
                .filter(binding -> readableRoleIds.contains(binding.getRoleId()))
                .map(UserSpaceRole::getSpaceId)
                .distinct()
                .toList();
    }

    /** 返回当前用户管理的空间及其下级主题 ID；平台管理员返回 null 表示全部。 */
    public List<Integer> managedSpaceIds() {
        User user = currentUser();
        if (isAdmin(user.getId())) {
            return null;
        }
        SysRole adminRole = findRoleByCode(ROLE_SPACE_ADMIN);
        if (adminRole == null) {
            return List.of();
        }
        Set<Integer> managedIds = userSpaceRoleMapper.selectList(new LambdaQueryWrapper<UserSpaceRole>()
                        .eq(UserSpaceRole::getUserId, user.getId())
                        .eq(UserSpaceRole::getRoleId, adminRole.getId())
                        .isNotNull(UserSpaceRole::getSpaceId))
                .stream()
                .map(UserSpaceRole::getSpaceId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (managedIds.isEmpty()) {
            return List.of();
        }
        List<OntologySpace> childSpaces = spaceMapper.selectList(new LambdaQueryWrapper<OntologySpace>()
                .isNotNull(OntologySpace::getParentSpaceId));
        boolean changed;
        do {
            changed = false;
            for (OntologySpace child : childSpaces) {
                if (child.getId() != null && managedIds.contains(child.getParentSpaceId())
                        && managedIds.add(child.getId())) {
                    changed = true;
                }
            }
        } while (changed);
        return List.copyOf(managedIds);
    }

    public boolean hasRoleInSpace(Integer userId, Integer spaceId, String roleCode) {
        if (userId == null || spaceId == null) {
            return false;
        }
        SysRole role = findRoleByCode(roleCode);
        if (role == null) {
            return false;
        }
        return userSpaceRoleMapper.selectCount(new LambdaQueryWrapper<UserSpaceRole>()
                .eq(UserSpaceRole::getUserId, userId)
                .eq(UserSpaceRole::getSpaceId, spaceId)
                .eq(UserSpaceRole::getRoleId, role.getId())) > 0;
    }

    private SysRole findRoleByCode(String roleCode) {
        return sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .last("limit 1"));
    }

    private void requireExistingSpace(Integer spaceId) {
        if (spaceId == null || spaceMapper.selectById(spaceId) == null) {
            throw new BusinessException("空间不存在", ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
    }

    private void deny(String message) {
        throw new BusinessException(message, ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
    }

    private boolean isOpenApiKeyRequest() {
        var context = UserContextHolder.get();
        return context != null && Boolean.TRUE.equals(context.getOpenApi());
    }
}
