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
public class OntologyOpenApiFunctionService extends OntologyOpenApiBaseService {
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

    public RestResult<?> list(OpenApiSpaceQueryParam p, String api, Integer page, Integer size) { return listFunctions(p, api, page, size); }
    public RestResult<?> listByCondition(FunctionListQueryParam p) { return listFunctions(p); }
    public RestResult<?> detail(Integer spaceId, String api, String version) { return functionDetail(spaceId, api, version); }
    public RestResult<?> versions(Integer spaceId, String api) { return functionVersions(spaceId, api); }
    public RestResult<?> create(FunctionCreateParam p) { return createFunction(p); }
    public RestResult<?> update(FunctionUpdateParam p) { return updateFunction(p); }
    public RestResult<?> delete(Integer spaceId, String api, String version) { return deleteFunction(spaceId, api, version); }
    public RestResult<?> publish(Integer spaceId, String api, String version) { return publishFunction(spaceId, api, version); }
    public RestResult<?> unpublish(Integer spaceId, String api, String version) { return unpublishFunction(spaceId, api, version); }
    public RestResult<?> execute(OpenApiFunctionExecuteParam p) { return executeFunction(p); }
}
