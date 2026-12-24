package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.converter.DataConverter;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkDirectionEnum;
import com.aircas.ptr.foundry.ontology.model.enums.SpaceTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.param.FunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.GlobalSearchParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.vo.IdentifierVO;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.GlobalSearchService;
import com.aircas.ptr.foundry.ontology.service.OntologyCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologyGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologySpaceService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.Locale;

/** OpenAPI 白名单服务。每个空间查询先校验资源读权限，再校验资源归属。 */
@Service
@RequiredArgsConstructor
public class OntologyOpenApiService {

    private final AuthorizationService authorizationService;
    private final OntologySpaceService spaceService;
    private final OntologyGroupService groupService;
    private final OntologyCategoryService categoryService;
    private final OntologyPropertyService propertyService;
    private final EntityService entityService;
    private final OntologyLinkGroupService linkService;
    private final GlobalSearchService globalSearchService;
    private final OntologyMetaService metaService;
    private final FunctionService functionService;
    private final OntologyActionService ontologyActionService;

    public RestResult<?> createObject(OpenApiObjectCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.OBJECT);
        OntologyMetaCreateParam internal = OntologyMetaCreateParam.builder()
                .spaceId(param.getSpaceId())
                .displayName(param.getDisplayName())
                .apiName(param.getApiName())
                .description(param.getDescription())
                .iconUrl(param.getIconUrl())
                .groupIds(param.getGroupIds())
                .parentOntologyUniqueIdentifier(param.getParentOntologyUniqueIdentifier())
                .categoryId(param.getCategoryId())
                .build();
        return RestResult.ofData(IdentifierVO.builder()
                .uniqueIdentifier(metaService.createOntology(internal))
                .build());
    }

    public RestResult<?> deleteObject(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireExistingObjectInSpace(spaceId, uniqueIdentifier);
        metaService.deleteOntology(uniqueIdentifier);
        return RestResult.success();
    }

    public RestResult<?> executeFunction(OpenApiFunctionExecuteParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.FUNCTION);
        FunctionExecuteParam internal = FunctionExecuteParam.builder()
                .functionApi(param.getFunctionApi())
                .version(param.getVersion())
                .parameters(param.getParameters())
                .ontologySpaceId(param.getSpaceId())
                .build();
        return RestResult.ofData(functionService.executeFunction(internal, true));
    }

    public RestResult<?> executeAction(OpenApiActionExecuteParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        requireExistingObjectInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifier());
        OntologyActionExecuteParam internal = OntologyActionExecuteParam.builder()
                .ontologyUniqueIdentifier(param.getOntologyUniqueIdentifier())
                .actionApi(param.getActionApi())
                .entityPrimaryKey(param.getEntityPrimaryKey())
                .shardIndex(param.getShardIndex())
                .shardTotal(param.getShardTotal())
                .build();
        return RestResult.ofData(ontologyActionService.executeAction(internal));
    }

    public RestResult<?> listObjects(OpenApiSpaceQueryParam param, Integer pageNum, Integer pageSize) {
        Integer spaceId = param.getSpaceId();
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        var objects = metaService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .select(OntologyMeta::getUniqueIdentifier, OntologyMeta::getOntologySpaceId,
                        OntologyMeta::getDisplayName, OntologyMeta::getApiName, OntologyMeta::getDescription)
                .orderByAsc(OntologyMeta::getId)).getRecords();
        return RestResult.ofData(objects.stream().map(object -> new ObjectSummary(
                object.getUniqueIdentifier(), object.getOntologySpaceId(), object.getDisplayName(),
                object.getApiName(), object.getDescription())).toList());
    }

    public RestResult<?> getObject(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(object);
    }

    public RestResult<?> listFunctions(OpenApiSpaceQueryParam param, String api, Integer pageNum, Integer pageSize) {
        Integer spaceId = param.getSpaceId();
        requireRead(spaceId, AuthorizationService.ResourceType.FUNCTION);
        var functions = functionService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, spaceId)
                .eq(api != null && !api.isBlank(), Function::getApi, api)
                .select(Function::getApi, Function::getVersion, Function::getDisplayName,
                        Function::getDescription, Function::getType, Function::getPublish,
                        Function::getOntologySpaceId)
                .orderByAsc(Function::getId)).getRecords();
        return RestResult.ofData(functions.stream().map(function -> new FunctionSummary(
                function.getApi(), function.getVersion(), function.getDisplayName(),
                function.getDescription(), function.getType(), function.getPublish(),
                function.getOntologySpaceId())).toList());
    }

    public RestResult<?> listActions(OpenApiSpaceQueryParam param, String api, Integer pageNum, Integer pageSize) {
        Integer spaceId = param.getSpaceId();
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        var actions = ontologyActionService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(api != null && !api.isBlank(), OntologyAction::getApi, api)
                .select(OntologyAction::getApi, OntologyAction::getDisplayName,
                        OntologyAction::getDescription, OntologyAction::getStatus,
                        OntologyAction::getOntologySpaceId)
                .orderByAsc(OntologyAction::getId)).getRecords();
        return RestResult.ofData(actions.stream().map(action -> new ActionSummary(
                action.getApi(), action.getDisplayName(), action.getDescription(),
                action.getStatus(), action.getOntologySpaceId())).toList());
    }

    public RestResult<?> spaces(Integer type,
                                String name) {
        requireOpenApiKey();
        var spaces = spaceService.querySpace(type == null ? SpaceTypeEnum.SPACE.getValue() : type).stream()
                .filter(space -> name == null || name.isBlank()
                        || name.equals(space.getApiName()) || name.equals(space.getDisplayName()))
                .filter(space -> canReadSpace(space.getSpaceId()))
                .toList();
        return RestResult.ofData(spaces);
    }

    public RestResult<?> groups(Integer spaceId) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        return RestResult.ofData(groupService.getGroupBySpaceId(spaceId));
    }

    public RestResult<?> categories(Integer spaceId) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        return RestResult.ofData(categoryService.getCategoryTree(spaceId));
    }

    public RestResult<?> searchObjects(Integer spaceId,
                                       String keyword,
                                       Integer pageNum,
                                       Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        var query = new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .select(OntologyMeta::getUniqueIdentifier, OntologyMeta::getOntologySpaceId,
                        OntologyMeta::getApiName, OntologyMeta::getDisplayName,
                        OntologyMeta::getDescription)
                .orderByAsc(OntologyMeta::getId);
        if (keyword != null && !keyword.isBlank()) {
            String search = keyword.trim();
            query.and(w -> w.like(OntologyMeta::getDisplayName, search)
                    .or().like(OntologyMeta::getApiName, search)
                    .or().like(OntologyMeta::getDescription, search));
        }
        return RestResult.ofData(metaService.page(new Page<>(pageNum, pageSize), query)
                .convert(item -> new ObjectSummary(item.getUniqueIdentifier(), item.getOntologySpaceId(),
                        item.getDisplayName(), item.getApiName(), item.getDescription())));
    }

    public RestResult<?> properties(Integer spaceId,
                                    String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                        .orderByAsc(OntologyProperty::getId))
                .stream().map(DataConverter::convertToPropertyInfoVO).toList());
    }

    public RestResult<?> propertyDetail(Integer spaceId,
                                        String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = propertyService.getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(property != null, "属性不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        requireObjectInSpace(spaceId, property.getOntologyUniqueIdentifier());
        return RestResult.ofData(DataConverter.convertToPropertyInfoVO(property));
    }

    public RestResult<?> instances(Integer spaceId,
                                   String ontologyUniqueIdentifier,
                                   String propertyName,
                                   String propertyValue,
                                   Integer pageNum,
                                   Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(entityService.getEntities(ontologyUniqueIdentifier,
                propertyName, propertyValue == null || propertyValue.isEmpty() ? null : propertyValue,
                pageNum, pageSize, true));
    }

    public RestResult<?> links(Integer spaceId,
                               String ontologyUniqueIdentifier,
                               String direction) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        OntologyLinkDirectionEnum linkDirection;
        try {
            linkDirection = direction == null || direction.isBlank()
                    ? OntologyLinkDirectionEnum.ALL
                    : OntologyLinkDirectionEnum.valueOf(direction.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("direction 只能为 ALL、FROM 或 TO", ResultCode.PARAM_ERROR,
                    HttpStatus.BAD_REQUEST);
        }
        var links = linkService.getLinksByOntologyUniqueIdentifier(ontologyUniqueIdentifier, linkDirection);
        if (links.isEmpty()) {
            return RestResult.ofData(links);
        }
        Set<String> allowed = linkService.list(new LambdaQueryWrapper<OntologyLinkGroup>()
                        .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                        .in(OntologyLinkGroup::getUniqueIdentifier,
                                links.stream().map(link -> link.getUniqueIdentifier()).toList())
                        .select(OntologyLinkGroup::getUniqueIdentifier))
                .stream().map(OntologyLinkGroup::getUniqueIdentifier).collect(java.util.stream.Collectors.toSet());
        return RestResult.ofData(links.stream()
                .filter(link -> allowed.contains(link.getUniqueIdentifier())).toList());
    }

    public RestResult<?> globalSearch(String keyword,
                                      Integer searchType,
                                      Integer size) {
        requireOpenApiKey();
        return RestResult.ofData(globalSearchService.search(new GlobalSearchParam(keyword, searchType, size)));
    }

    private void requireObjectInSpace(Integer spaceId, String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
    }

    private void requireExistingObjectInSpace(Integer spaceId, String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
    }

    private void requireRead(Integer spaceId, AuthorizationService.ResourceType type) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId, type, AuthorizationService.Operation.READ);
    }

    private void requireWrite(Integer spaceId, AuthorizationService.ResourceType type) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId, type, AuthorizationService.Operation.WRITE);
    }

    private boolean canReadSpace(Integer spaceId) {
        if (spaceId == null) {
            return false;
        }
        Set<String> codes = authorizationService.getPermissionCodes(spaceId,
                authorizationService.currentUser().getId());
        return codes.contains("SPACE_READ") || codes.contains("SPACE_WRITE");
    }

    private void requireOpenApiKey() {
        var context = UserContextHolder.get();
        if (context == null || !Boolean.TRUE.equals(context.getOpenApi())) {
            throw new BusinessException("该接口只能通过 OpenAPI Key 调用",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
    }

    public record ObjectSummary(String uniqueIdentifier, Integer spaceId, String displayName,
                                String apiName, String description) {}

    public record FunctionSummary(String functionApi, String version, String displayName,
                                  String description, com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum type,
                                  Integer publishStatus, Integer spaceId) {}

    public record ActionSummary(String actionApi, String displayName, String description,
                                Integer status, Integer spaceId) {}
}
