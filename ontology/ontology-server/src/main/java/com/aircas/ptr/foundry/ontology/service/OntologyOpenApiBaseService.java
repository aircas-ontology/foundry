package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.*;
import com.aircas.ptr.foundry.common.exception.*;
import com.aircas.ptr.foundry.common.util.*;
import com.aircas.ptr.foundry.ontology.converter.*;
import com.aircas.ptr.foundry.ontology.context.*;
import com.aircas.ptr.foundry.ontology.model.dto.*;
import com.aircas.ptr.foundry.ontology.model.enums.*;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.*;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.util.*;
import java.util.stream.Collectors;
public abstract class OntologyOpenApiBaseService {

    @Autowired protected AuthorizationService authorizationService;
    @Autowired protected OntologySpaceService spaceService;
    @Autowired protected OntologyGroupService groupService;
    @Autowired protected OntologyCategoryService categoryService;
    @Autowired protected OntologyPropertyService propertyService;
    @Autowired protected EntityService entityService;
    @Autowired protected OntologyLinkGroupService linkService;
    @Autowired protected GlobalSearchService globalSearchService;
    @Autowired protected OntologyMetaService metaService;
    @Autowired protected FunctionService functionService;
    @Autowired protected OntologyActionService ontologyActionService;
    @Autowired protected ActionHandleTaskService actionHandleTaskService;
    @Autowired protected ActionHandleRuleService actionHandleRuleService;
    @Autowired protected ScriptParamParseService scriptParamParseService;
    protected void requireMetaInSpace(Integer spaceId, String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
    }

    protected OntologyMeta requireExistingMeta(String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(object != null, "对象不存在", HttpStatus.NOT_FOUND);
        return object;
    }

    protected Integer metaSpaceId(String identifier) {
        return requireExistingMeta(identifier).getOntologySpaceId();
    }

    protected OntologyProperty requireExistingProperty(String identifier) {
        OntologyProperty property = propertyService.getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(property != null, "属性不存在", HttpStatus.NOT_FOUND);
        return property;
    }

    protected OntologyLinkGroup requireExistingLink(String identifier) {
        OntologyLinkGroup link = linkService.getOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getUniqueIdentifier, identifier));
        PreconditionUtils.checkArgument(link != null, "关系不存在", HttpStatus.NOT_FOUND);
        return link;
    }

    protected OntologyAction requireExistingAction(Integer spaceId, String actionApi) {
        OntologyAction action = ontologyActionService.getOne(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(OntologyAction::getApi, actionApi));
        PreconditionUtils.checkArgument(action != null, "行为不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return action;
    }

    protected void requireActionInSpace(Integer spaceId, String actionApi) {
        requireExistingAction(spaceId, actionApi);
    }

    protected void requireActionObjectsInSpace(ActionCreateOrUpdateParam param) {
        if (param.getOntologyIdentifier() != null && !param.getOntologyIdentifier().isBlank()) {
            requireMetaInSpace(param.getOntologySpaceId(), param.getOntologyIdentifier());
        }
    }

    protected Integer scheduleSpaceId(com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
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

    protected void parseFunctionParameters(FunctionCreateParam param) {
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

    protected void parseFunctionParameters(FunctionUpdateParam param) {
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

    protected void ensureParseSuccessful(ScriptParseResultVO result) {
        if (result == null || result.getStatus() != ScriptParseStatus.OK) {
            throw new BusinessException("函数脚本参数解析失败：" +
                    (result == null ? "未知错误" : result.getMessage()),
                    ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
    }

    protected List<FunctionParamDTO> toFunctionParams(List<ScriptParsedParamVO> params) {
        if (params == null) {
            return List.of();
        }
        return params.stream().map(this::toFunctionParam).toList();
    }

    protected FunctionParamDTO toFunctionParam(ScriptParsedParamVO param) {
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

    protected void requireExistingMetaInSpace(Integer spaceId, String identifier) {
        OntologyMeta object = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, identifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
    }

    protected void requireRead(Integer spaceId, AuthorizationService.ResourceType type) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId, type, AuthorizationService.Operation.READ);
    }

    protected void requireWrite(Integer spaceId, AuthorizationService.ResourceType type) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId, type, AuthorizationService.Operation.WRITE);
    }

    protected boolean canReadSpace(Integer spaceId) {
        if (spaceId == null) {
            return false;
        }
        Set<String> codes = authorizationService.getPermissionCodes(spaceId,
                authorizationService.currentUser().getId());
        return codes.contains("SPACE_READ") || codes.contains("SPACE_WRITE");
    }

    protected void requireOpenApiKey() {
        var context = UserContextHolder.get();
        if (context == null || !Boolean.TRUE.equals(context.getOpenApi())) {
            throw new BusinessException("该接口只能通过 OpenAPI Key 调用",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
    }

    protected FunctionParameterSummary toFunctionParameterSummary(FunctionParameterVO param) {
        return new FunctionParameterSummary(param.getParamId(), param.getParamName(), param.getParamType(),
                param.getCategory(), param.getParamOrder(), param.getParamSchema(), param.getDescription(),
                param.getFields() == null ? List.of() : param.getFields().stream()
                        .map(this::toFunctionParameterSummary).toList());
    }

    protected ActionParameterSummary toActionParameterSummary(ActionParamMappingVO param) {
        return new ActionParameterSummary(param.getFunctionParamId(), param.getParameterName(),
                param.getParamType(), param.getCategory(), param.getSourceType(), param.getParamPath(),
                param.getOntologyUniqueIdentifier(), param.getPropertyUniqueIdentifier(), param.getOutputMode());
    }

    protected InstancePropertySummary toInstancePropertySummary(EntityPropertyDetailVO property) {
        return new InstancePropertySummary(property.getPropertyUniqIdentifier(),
                property.getPropertyApiName(), property.getPropertyDisplayName(), property.getPropertyValues(),
                property.getCategoryId(), property.getMetadata());
    }

    public record MetaSummary(String uniqueIdentifier, Integer spaceId, String displayName,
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
