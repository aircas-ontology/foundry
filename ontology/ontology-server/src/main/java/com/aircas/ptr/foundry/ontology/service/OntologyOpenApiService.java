package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.converter.DataConverter;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkDirectionEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionLanguageEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ScriptParseStatus;
import com.aircas.ptr.foundry.ontology.model.enums.SpaceTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
import com.aircas.ptr.foundry.ontology.model.param.FunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionListQueryParam;
import com.aircas.ptr.foundry.ontology.model.param.GlobalSearchParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionCreateOrUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.param.ScriptParseParam;
import com.aircas.ptr.foundry.ontology.model.dto.FunctionParamDTO;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.vo.IdentifierVO;
import com.aircas.ptr.foundry.ontology.model.vo.FunctionParameterVO;
import com.aircas.ptr.foundry.ontology.model.vo.ScriptParseResultVO;
import com.aircas.ptr.foundry.ontology.model.vo.ScriptParsedParamVO;
import com.aircas.ptr.foundry.ontology.model.vo.ActionParamMappingVO;
import com.aircas.ptr.foundry.ontology.model.vo.EntityPropertyDetailVO;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.GlobalSearchService;
import com.aircas.ptr.foundry.ontology.service.OntologyCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologyGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologySpaceService;
import com.aircas.ptr.foundry.ontology.service.ScriptParamParseService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.Locale;
import java.util.List;
import java.util.stream.Collectors;

/** OpenAPI 白名单服务。每个空间查询先校验资源读权限，再校验资源归属。 */
@Service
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
    private final ActionHandleTaskService actionHandleTaskService;
    private final ActionHandleRuleService actionHandleRuleService;
    private final ScriptParamParseService scriptParamParseService;

    @Autowired
    public OntologyOpenApiService(AuthorizationService authorizationService,
                                  OntologySpaceService spaceService,
                                  OntologyGroupService groupService,
                                  OntologyCategoryService categoryService,
                                  OntologyPropertyService propertyService,
                                  EntityService entityService,
                                  OntologyLinkGroupService linkService,
                                  GlobalSearchService globalSearchService,
                                  OntologyMetaService metaService,
                                  FunctionService functionService,
                                  OntologyActionService ontologyActionService,
                                  ActionHandleTaskService actionHandleTaskService,
                                  ActionHandleRuleService actionHandleRuleService,
                                  ScriptParamParseService scriptParamParseService) {
        this.authorizationService = authorizationService;
        this.spaceService = spaceService;
        this.groupService = groupService;
        this.categoryService = categoryService;
        this.propertyService = propertyService;
        this.entityService = entityService;
        this.linkService = linkService;
        this.globalSearchService = globalSearchService;
        this.metaService = metaService;
        this.functionService = functionService;
        this.ontologyActionService = ontologyActionService;
        this.actionHandleTaskService = actionHandleTaskService;
        this.actionHandleRuleService = actionHandleRuleService;
        this.scriptParamParseService = scriptParamParseService;
    }

    /** 兼容既有单元测试和内部构造方式；仅查询旧接口会用到这组依赖。 */
    public OntologyOpenApiService(AuthorizationService authorizationService,
                                  OntologySpaceService spaceService,
                                  OntologyGroupService groupService,
                                  OntologyCategoryService categoryService,
                                  OntologyPropertyService propertyService,
                                  EntityService entityService,
                                  OntologyLinkGroupService linkService,
                                  GlobalSearchService globalSearchService,
                                  OntologyMetaService metaService,
                                  FunctionService functionService,
                                  OntologyActionService ontologyActionService) {
        this(authorizationService, spaceService, groupService, categoryService, propertyService,
                entityService, linkService, globalSearchService, metaService, functionService,
                ontologyActionService, null, null, null);
    }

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

    public RestResult<?> updateObject(OntologyUpdateParam param) {
        OntologyMeta object = requireExistingObject(param.getOntologyIdentifier());
        requireWrite(object.getOntologySpaceId(), AuthorizationService.ResourceType.OBJECT);
        metaService.updateMeta(param);
        return RestResult.success();
    }

    public RestResult<?> updateObject(OpenApiObjectUpdateParam param) {
        OntologyMeta object = requireExistingObject(param.getUniqueIdentifier());
        requireWrite(object.getOntologySpaceId(), AuthorizationService.ResourceType.OBJECT);
        OntologyUpdateParam internal = OntologyUpdateParam.builder()
                .ontologyIdentifier(param.getUniqueIdentifier())
                .icon(param.getIcon())
                .apiName(param.getApiName())
                .displayName(param.getDisplayName())
                .description(param.getDescription())
                .groupIds(param.getGroupIds())
                .categoryId(param.getCategoryId())
                .build();
        metaService.updateMeta(internal);
        return RestResult.success();
    }

    public RestResult<?> listProperties(Integer spaceId, String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.getPropertyInfoByOntologyId(ontologyUniqueIdentifier));
    }

    public RestResult<?> propertyDetailsByObject(Integer spaceId, String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.getPropertyDetailByOntologyId(ontologyUniqueIdentifier));
    }

    public RestResult<?> getProperty(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = requireExistingProperty(uniqueIdentifier);
        requireObjectInSpace(spaceId, property.getOntologyUniqueIdentifier());
        return RestResult.ofData(propertyService.getPropertyDetailById(uniqueIdentifier));
    }

    public RestResult<?> createProperty(OntologyPropertyCreateParam param) {
        Integer spaceId = objectSpaceId(param.getOntologyIdentifier());
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        propertyService.createProperty(param);
        return RestResult.success();
    }

    public RestResult<?> updateProperty(OntologyPropertyUpdateParam param) {
        OntologyProperty property = requireExistingProperty(param.getUniqueIdentifier());
        Integer spaceId = objectSpaceId(property.getOntologyUniqueIdentifier());
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        propertyService.updateProperty(param);
        return RestResult.success();
    }

    public RestResult<?> deleteProperty(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = requireExistingProperty(uniqueIdentifier);
        requireObjectInSpace(spaceId, property.getOntologyUniqueIdentifier());
        propertyService.deleteProperty(uniqueIdentifier);
        return RestResult.success();
    }

    public RestResult<?> listLinks(Integer spaceId, String relationName, Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        return RestResult.ofData(linkService.pageGetLinkObjects(spaceId, relationName, pageNum, pageSize));
    }

    public RestResult<?> getLink(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = requireExistingLink(uniqueIdentifier);
        PreconditionUtils.checkArgument(spaceId.equals(link.getOntologySpaceId()),
                "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(linkService.getLinkByUniqueIdentifier(uniqueIdentifier));
    }

    public RestResult<?> createLink(OntologyLinkCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.RELATION);
        requireObjectInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifierFrom());
        requireObjectInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifierTo());
        return RestResult.ofData(IdentifierVO.builder()
                .uniqueIdentifier(linkService.createLink(param)).build());
    }

    public RestResult<?> updateLink(OntologyLinkUpdateParam param) {
        OntologyLinkGroup link = requireExistingLink(param.getUniqueIdentifier());
        requireWrite(link.getOntologySpaceId(), AuthorizationService.ResourceType.RELATION);
        linkService.updateLink(param);
        return RestResult.success();
    }

    public RestResult<?> deleteLink(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = requireExistingLink(uniqueIdentifier);
        PreconditionUtils.checkArgument(spaceId.equals(link.getOntologySpaceId()),
                "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        linkService.deleteLinkByLinkUniqueIdentifier(uniqueIdentifier);
        return RestResult.success();
    }

    public RestResult<?> listFunctions(FunctionListQueryParam param) {
        requireRead(param.getOntologySpaceId(), AuthorizationService.ResourceType.FUNCTION);
        return RestResult.ofData(functionService.getFunctions(param));
    }

    public RestResult<?> createFunction(FunctionCreateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.FUNCTION);
        parseFunctionParameters(param);
        functionService.createFunction(param);
        return RestResult.success();
    }

    public RestResult<?> updateFunction(FunctionUpdateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.FUNCTION);
        parseFunctionParameters(param);
        functionService.updateFunction(param);
        return RestResult.success();
    }

    public RestResult<?> deleteFunction(Integer spaceId, String functionApi, String version) {
        requireWrite(spaceId, AuthorizationService.ResourceType.FUNCTION);
        functionService.deleteByApi(spaceId, functionApi, version);
        return RestResult.success();
    }

    public RestResult<?> publishFunction(Integer spaceId, String functionApi, String version) {
        requireWrite(spaceId, AuthorizationService.ResourceType.FUNCTION);
        functionService.publishFunction(spaceId, functionApi, version);
        return RestResult.success();
    }

    public RestResult<?> unpublishFunction(Integer spaceId, String functionApi, String version) {
        requireWrite(spaceId, AuthorizationService.ResourceType.FUNCTION);
        functionService.unpublishFunction(spaceId, functionApi, version);
        return RestResult.success();
    }

    public RestResult<?> createAction(ActionCreateOrUpdateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionObjectsInSpace(param);
        ontologyActionService.createAction(param);
        return RestResult.success();
    }

    public RestResult<?> updateAction(ActionCreateOrUpdateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionObjectsInSpace(param);
        ontologyActionService.updateAction(param);
        return RestResult.success();
    }

    public RestResult<?> deleteAction(Integer spaceId, String actionApi) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        OntologyAction action = requireExistingAction(spaceId, actionApi);
        ontologyActionService.deleteActionByApi(action.getOntologySpaceId(), action.getApi());
        return RestResult.success();
    }

    public RestResult<?> createScheduling(ActionSchedulingCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionInSpace(param.getSpaceId(), param.getActionApi());
        ontologyActionService.createScheduling(param);
        return RestResult.success();
    }

    public RestResult<?> updateScheduling(ActionSchedulingUpdateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        Integer scheduleSpaceId = scheduleSpaceId(param.getType(), param.getId());
        PreconditionUtils.checkArgument(param.getSpaceId().equals(scheduleSpaceId),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        requireActionInSpace(param.getSpaceId(), param.getActionApi());
        ontologyActionService.updateScheduling(param);
        return RestResult.success();
    }

    public RestResult<?> listScheduling(Integer spaceId, Integer pageNum, Integer pageSize,
                                        String name, com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        return RestResult.ofData(ontologyActionService.listScheduling(pageNum, pageSize, name, type, spaceId));
    }

    public RestResult<?> schedulingDetail(Integer spaceId, Long id,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(ontologyActionService.getSchedulingDetailById(id, type));
    }

    public RestResult<?> deleteScheduling(Integer spaceId,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                          Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.removeScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> startScheduling(Integer spaceId,
                                         com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                         Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.startScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> stopScheduling(Integer spaceId,
                                        com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                        Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.stopScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> schedulingResult(Integer spaceId, Long id,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                          com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                                          java.util.Date beginTime, java.util.Date endTime,
                                          Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        Integer ownerSpaceId;
        if (com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum.MANUAL.equals(type)) {
            OntologyAction action = ontologyActionService.getById(id);
            PreconditionUtils.checkArgument(action != null, "行为不存在", HttpStatus.NOT_FOUND);
            ownerSpaceId = action.getOntologySpaceId();
        } else {
            ownerSpaceId = scheduleSpaceId(type, id);
        }
        PreconditionUtils.checkArgument(spaceId.equals(ownerSpaceId), "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(ontologyActionService.getSchedulingResult(id, type, taskStatus,
                beginTime, endTime, pageNum, pageSize));
    }

    public RestResult<?> executeLogs(Integer spaceId, String actionApi,
                                     com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                     com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                                     java.util.Date beginTime, java.util.Date endTime,
                                     Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        requireActionInSpace(spaceId, actionApi);
        return RestResult.ofData(ontologyActionService.listExecuteLogs(spaceId, actionApi, type,
                taskStatus, beginTime, endTime, pageNum, pageSize));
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
                .orderByAsc(OntologyMeta::getId));
        return RestResult.ofData(objects.convert(object -> new ObjectSummary(
                object.getUniqueIdentifier(), object.getOntologySpaceId(), object.getDisplayName(),
                object.getApiName(), object.getDescription())));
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
                .orderByAsc(Function::getId));
        return RestResult.ofData(functions.convert(function -> new FunctionSummary(
                function.getApi(), function.getVersion(), function.getDisplayName(),
                function.getDescription(), function.getType(), function.getPublish(),
                function.getOntologySpaceId())));
    }

    public RestResult<?> functionDetail(Integer spaceId, String functionApi, String version) {
        requireRead(spaceId, AuthorizationService.ResourceType.FUNCTION);
        var detail = functionService.getFunctionDetailByApi(spaceId, functionApi, version);
        return RestResult.ofData(new FunctionDetailSummary(
                detail.getFunctionApi(), detail.getVersion(), detail.getDisplayName(),
                detail.getDescription(), detail.getType(), detail.getLanguage(), detail.getModel(),
                detail.getPublishStatus(), detail.getOntologySpaceId(),
                detail.getParams() == null ? List.of() : detail.getParams().stream()
                        .map(this::toFunctionParameterSummary).toList()));
    }

    public RestResult<?> functionVersions(Integer spaceId, String functionApi) {
        requireRead(spaceId, AuthorizationService.ResourceType.FUNCTION);
        return RestResult.ofData(functionService.listVersionsByApi(spaceId, functionApi));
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
                .orderByAsc(OntologyAction::getId));
        return RestResult.ofData(actions.convert(action -> new ActionSummary(
                action.getApi(), action.getDisplayName(), action.getDescription(),
                action.getStatus(), action.getOntologySpaceId())));
    }

    public RestResult<?> actionDetail(Integer spaceId, String actionApi) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        OntologyAction action = ontologyActionService.getOne(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(OntologyAction::getApi, actionApi));
        PreconditionUtils.checkArgument(action != null, "行为不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        var detail = ontologyActionService.getActionByApi(spaceId, actionApi);
        return RestResult.ofData(new ActionDetailSummary(
                detail.getActionApi(), detail.getDisplayName(), detail.getDescription(),
                detail.getStatus(), detail.getActionKind(), detail.getSubjectType(),
                detail.getOperation(), detail.getFunctionApi(), spaceId,
                action.getOntologyUniqueIdentifier() == null ? List.of() : action.getOntologyUniqueIdentifier(),
                detail.getMappingIns() == null ? List.of() : detail.getMappingIns().stream()
                        .map(this::toActionParameterSummary).toList()));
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

    public RestResult<?> instanceDetail(Integer spaceId, String ontologyUniqueIdentifier,
                                        String entityPrimaryKey) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireObjectInSpace(spaceId, ontologyUniqueIdentifier);
        Set<String> visibleProperties = propertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                        .eq(OntologyProperty::getVisibility, 1)
                        .select(OntologyProperty::getUniqueIdentifier))
                .stream().map(OntologyProperty::getUniqueIdentifier).collect(Collectors.toSet());
        var details = entityService.getEntityDetail(ontologyUniqueIdentifier, entityPrimaryKey);
        PreconditionUtils.checkArgument(details != null && !details.isEmpty(),
                "实例不存在或对象未绑定实例数据", HttpStatus.NOT_FOUND);
        return RestResult.ofData(new InstanceDetailSummary(ontologyUniqueIdentifier, entityPrimaryKey,
                details.stream()
                        .filter(detail -> visibleProperties.contains(detail.getPropertyUniqIdentifier()))
                        .map(this::toInstancePropertySummary).toList()));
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

    public RestResult<?> linkDetail(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = linkService.getOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(link != null, "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(linkService.getLinkByUniqueIdentifier(uniqueIdentifier));
    }

    public RestResult<?> pageLinks(Integer spaceId, String relationName, Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        return RestResult.ofData(linkService.pageGetLinkObjects(spaceId, relationName, pageNum, pageSize));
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

    private OntologyMeta requireExistingObject(String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(object != null, "对象不存在", HttpStatus.NOT_FOUND);
        return object;
    }

    private Integer objectSpaceId(String identifier) {
        return requireExistingObject(identifier).getOntologySpaceId();
    }

    private OntologyProperty requireExistingProperty(String identifier) {
        OntologyProperty property = propertyService.getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(property != null, "属性不存在", HttpStatus.NOT_FOUND);
        return property;
    }

    private OntologyLinkGroup requireExistingLink(String identifier) {
        OntologyLinkGroup link = linkService.getOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(link != null, "关系不存在", HttpStatus.NOT_FOUND);
        return link;
    }

    private OntologyAction requireExistingAction(Integer spaceId, String actionApi) {
        OntologyAction action = ontologyActionService.getOne(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(OntologyAction::getApi, actionApi));
        PreconditionUtils.checkArgument(action != null, "行为不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return action;
    }

    private void requireActionInSpace(Integer spaceId, String actionApi) {
        requireExistingAction(spaceId, actionApi);
    }

    private void requireActionObjectsInSpace(ActionCreateOrUpdateParam param) {
        if (param.getOntologyIdentifier() != null && !param.getOntologyIdentifier().isBlank()) {
            requireObjectInSpace(param.getOntologySpaceId(), param.getOntologyIdentifier());
        }
    }

    private Integer scheduleSpaceId(com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                    Long id) {
        Object scheduling;
        if (com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum.TASK.equals(type)) {
            scheduling = actionHandleTaskService.getById(id);
        } else if (com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum.RULE.equals(type)) {
            scheduling = actionHandleRuleService.getById(id);
        } else {
            throw new BusinessException("调度类型只支持 TASK 或 RULE", ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
        PreconditionUtils.checkArgument(scheduling != null, "调度不存在", HttpStatus.NOT_FOUND);
        if (scheduling instanceof ActionHandleTask task) {
            return task.getOntologySpaceId();
        }
        return ((ActionHandleRule) scheduling).getOntologySpaceId();
    }

    private void parseFunctionParameters(FunctionCreateParam param) {
        if (param.getType() != com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum.CUSTOMIZE
                || param.getCode() == null || param.getCode().isBlank()) {
            return;
        }
        FunctionLanguageEnum language = param.getLanguage() == null ? FunctionLanguageEnum.GROOVY : param.getLanguage();
        ScriptParseResultVO result = scriptParamParseService.parseParams(
                new ScriptParseParam().setLanguage(language).setCode(param.getCode()));
        ensureParseSuccessful(result);
        if (Boolean.TRUE.equals(result.getParsed())) {
            param.setParameters(toFunctionParams(result.getParameters()));
        }
    }

    private void parseFunctionParameters(FunctionUpdateParam param) {
        if (param.getCode() == null || param.getCode().isBlank()) {
            return;
        }
        Function function = functionService.getOne(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, param.getOntologySpaceId())
                .eq(Function::getApi, param.getFunctionApi())
                .eq(Function::getVersion, param.getVersion()));
        if (function == null || function.getType() != com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum.CUSTOMIZE) {
            return;
        }
        FunctionLanguageEnum language = function.getLanguage() == null ? FunctionLanguageEnum.GROOVY : function.getLanguage();
        ScriptParseResultVO result = scriptParamParseService.parseParams(
                new ScriptParseParam().setLanguage(language).setCode(param.getCode()));
        ensureParseSuccessful(result);
        if (Boolean.TRUE.equals(result.getParsed())) {
            param.setParameters(toFunctionParams(result.getParameters()));
        }
    }

    private void ensureParseSuccessful(ScriptParseResultVO result) {
        if (result == null || result.getStatus() != ScriptParseStatus.OK) {
            throw new BusinessException("函数脚本参数解析失败：" +
                    (result == null ? "未知错误" : result.getMessage()),
                    ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
    }

    private List<FunctionParamDTO> toFunctionParams(List<ScriptParsedParamVO> params) {
        if (params == null) {
            return List.of();
        }
        return params.stream().map(this::toFunctionParam).toList();
    }

    private FunctionParamDTO toFunctionParam(ScriptParsedParamVO param) {
        return FunctionParamDTO.builder()
                .paramName(param.getParamName())
                .paramType(param.getParamType())
                .category(param.getCategory())
                .paramOrder(param.getParamOrder())
                .referenceType(param.getReferenceType())
                .paramSchema(param.getParamSchema())
                .description(param.getDescription())
                .fields(param.getFields() == null ? null : param.getFields().stream()
                        .map(this::toFunctionParam).toList())
                .build();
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

    private FunctionParameterSummary toFunctionParameterSummary(FunctionParameterVO param) {
        return new FunctionParameterSummary(param.getParamId(), param.getParamName(), param.getParamType(),
                param.getCategory(), param.getParamOrder(), param.getParamSchema(), param.getDescription(),
                param.getFields() == null ? List.of() : param.getFields().stream()
                        .map(this::toFunctionParameterSummary).toList());
    }

    private ActionParameterSummary toActionParameterSummary(ActionParamMappingVO param) {
        return new ActionParameterSummary(param.getFunctionParamId(), param.getParameterName(),
                param.getParamType(), param.getCategory(), param.getSourceType(), param.getParamPath(),
                param.getOntologyUniqueIdentifier(), param.getPropertyUniqueIdentifier(), param.getOutputMode());
    }

    private InstancePropertySummary toInstancePropertySummary(EntityPropertyDetailVO property) {
        return new InstancePropertySummary(property.getPropertyUniqIdentifier(),
                property.getPropertyApiName(), property.getPropertyDisplayName(), property.getPropertyValues(),
                property.getCategoryId(), property.getMetadata());
    }

    public record ObjectSummary(String uniqueIdentifier, Integer spaceId, String displayName,
                                String apiName, String description) {}

    public record FunctionSummary(String functionApi, String version, String displayName,
                                  String description, com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum type,
                                  Integer publishStatus, Integer spaceId) {}

    public record ActionSummary(String actionApi, String displayName, String description,
                                Integer status, Integer spaceId) {}

    public record FunctionDetailSummary(String functionApi, String version, String displayName,
                                        String description,
                                        com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum type,
                                        com.aircas.ptr.foundry.ontology.model.enums.FunctionLanguageEnum language,
                                        com.aircas.ptr.foundry.ontology.model.enums.FunctionModelEnum model,
                                        Integer publishStatus, Integer spaceId,
                                        List<FunctionParameterSummary> parameters) {}

    public record FunctionParameterSummary(Long paramId, String paramName, String paramType,
                                           com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum category,
                                           Integer paramOrder, String paramSchema, String description,
                                           List<FunctionParameterSummary> fields) {}

    public record ActionDetailSummary(String actionApi, String displayName, String description,
                                      Integer status,
                                      com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum actionKind,
                                      com.aircas.ptr.foundry.ontology.model.enums.ActionSubjectTypeEnum subjectType,
                                      com.aircas.ptr.foundry.ontology.model.enums.ActionOperationEnum operation,
                                      String functionApi, Integer spaceId, List<String> ontologyUniqueIdentifiers,
                                      List<ActionParameterSummary> parameterMappings) {}

    public record ActionParameterSummary(Long functionParamId, String parameterName, String paramType,
                                         com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum category,
                                         ActionParamSourceEnum sourceType, String paramPath,
                                         String ontologyUniqueIdentifier, String propertyUniqueIdentifier,
                                         com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum outputMode) {}

    public record InstanceDetailSummary(String ontologyUniqueIdentifier, Object entityPrimaryKey,
                                        List<InstancePropertySummary> properties) {}

    public record InstancePropertySummary(String propertyUniqueIdentifier, String propertyApiName,
                                          String propertyDisplayName, List<Object> propertyValues,
                                          Integer categoryId, String metadata) {}
}
