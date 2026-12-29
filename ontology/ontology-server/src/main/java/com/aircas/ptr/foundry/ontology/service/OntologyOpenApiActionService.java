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
import org.springframework.stereotype.Service;

@Service
public class OntologyOpenApiActionService extends OntologyOpenApiBaseService {
    public RestResult<Void> createAction(ActionCreateOrUpdateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionObjectsInSpace(param);
        ontologyActionService.createAction(param);
        return RestResult.success();
    }

    public RestResult<Void> updateAction(ActionCreateOrUpdateParam param) {
        requireWrite(param.getOntologySpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionObjectsInSpace(param);
        ontologyActionService.updateAction(param);
        return RestResult.success();
    }

    public RestResult<Void> deleteAction(Integer spaceId, String actionApi) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        OntologyAction action = requireExistingAction(spaceId, actionApi);
        ontologyActionService.deleteActionByApi(action.getOntologySpaceId(), action.getApi());
        return RestResult.success();
    }
    public RestResult<String> executeAction(OpenApiActionExecuteParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        requireExistingMetaInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifier());
        OntologyActionExecuteParam internal = OntologyActionExecuteParam.builder()
                .ontologyUniqueIdentifier(param.getOntologyUniqueIdentifier())
                .actionApi(param.getActionApi())
                .entityPrimaryKey(param.getEntityPrimaryKey())
                .shardIndex(param.getShardIndex())
                .shardTotal(param.getShardTotal())
                .build();
        return RestResult.ofData(ontologyActionService.executeAction(internal));
    }

    public RestResult<PageResult<ActionSummary>> listActions(OpenApiSpaceQueryParam param, String api, Integer pageNum, Integer pageSize) {
        Integer spaceId = param.getSpaceId();
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        var actions = ontologyActionService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(api != null && !api.isBlank(), OntologyAction::getApi, api)
                .select(OntologyAction::getApi, OntologyAction::getDisplayName,
                        OntologyAction::getDescription, OntologyAction::getStatus,
                        OntologyAction::getOntologySpaceId)
                .orderByAsc(OntologyAction::getId));
        return RestResult.ofData(PageResult.of(actions.convert(action -> new ActionSummary(
                action.getApi(), action.getDisplayName(), action.getDescription(),
                action.getStatus(), action.getOntologySpaceId()))));
    }

    public RestResult<ActionDetailSummary> actionDetail(Integer spaceId, String actionApi) {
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

    public RestResult<PageResult<ActionSummary>> list(OpenApiSpaceQueryParam p, String api, Integer page, Integer size) { return listActions(p, api, page, size); }
    public RestResult<ActionDetailSummary> detail(Integer spaceId, String api) { return actionDetail(spaceId, api); }
    public RestResult<Void> create(ActionCreateOrUpdateParam p) { return createAction(p); }
    public RestResult<Void> update(ActionCreateOrUpdateParam p) { return updateAction(p); }
    public RestResult<Void> delete(Integer spaceId, String api) { return deleteAction(spaceId, api); }
    public RestResult<String> execute(OpenApiActionExecuteParam p) { return executeAction(p); }
}
