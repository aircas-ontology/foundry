package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.param.FunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.vo.IdentifierVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.FunctionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.FunctionService;
import com.aircas.ptr.foundry.ontology.service.OntologyActionService;
import com.aircas.ptr.foundry.ontology.service.OntologyMetaService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** OpenAPI 对外白名单入口。DTO 显式携带 spaceId，按 spaceId 判断 OpenAPI 用户角色权限。 */
@Tag(name = "OpenAPI")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiController {

    private final AuthorizationService authorizationService;
    private final OntologyMetaMapper metaMapper;
    private final FunctionMapper functionMapper;
    private final OntologyActionMapper actionMapper;
    private final OntologyMetaService metaService;
    private final FunctionService functionService;
    private final OntologyActionService ontologyActionService;

    @GetMapping("/objects")
    @Operation(summary = "查询空间对象列表")
    public RestResult<?> listObjects(@Valid @ModelAttribute OpenApiSpaceQueryParam param) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.READ);
        List<OntologyMeta> objects = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, param.getSpaceId())
                .orderByAsc(OntologyMeta::getId));
        return RestResult.ofData(objects);
    }

    @GetMapping("/objects/detail")
    @Operation(summary = "查询对象详情")
    public RestResult<?> getObject(@RequestParam Integer spaceId,
                                   @RequestParam String uniqueIdentifier) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId,
                AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.READ);
        return RestResult.ofData(requireObjectInSpace(spaceId, uniqueIdentifier));
    }

    @PostMapping("/objects")
    @Operation(summary = "创建对象")
    public RestResult<?> createObject(@RequestBody @Valid OpenApiObjectCreateParam param) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.WRITE);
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

    @DeleteMapping("/objects")
    @Operation(summary = "删除对象")
    public RestResult<?> deleteObject(@RequestParam Integer spaceId,
                                      @RequestParam String uniqueIdentifier) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(spaceId,
                AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.WRITE);
        requireObjectInSpace(spaceId, uniqueIdentifier);
        metaService.deleteOntology(uniqueIdentifier);
        return RestResult.success();
    }

    @GetMapping("/functions")
    @Operation(summary = "查询空间函数列表")
    public RestResult<?> listFunctions(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                       @RequestParam(required = false) String api) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.FUNCTION, AuthorizationService.Operation.READ);
        return RestResult.ofData(functionMapper.selectList(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, param.getSpaceId())
                .eq(api != null && !api.isBlank(), Function::getApi, api)
                .orderByAsc(Function::getId)));
    }

    @PostMapping("/functions/execute")
    @Operation(summary = "执行函数")
    public RestResult<?> executeFunction(@RequestBody @Valid OpenApiFunctionExecuteParam param) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.FUNCTION, AuthorizationService.Operation.WRITE);
        FunctionExecuteParam internal = FunctionExecuteParam.builder()
                .functionApi(param.getFunctionApi())
                .version(param.getVersion())
                .parameters(param.getParameters())
                .ontologySpaceId(param.getSpaceId())
                .build();
        return RestResult.ofData(functionService.executeFunction(internal, true));
    }

    @GetMapping("/actions")
    @Operation(summary = "查询空间行为列表")
    public RestResult<?> listActions(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                     @RequestParam(required = false) String api) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.ACTION, AuthorizationService.Operation.READ);
        return RestResult.ofData(actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, param.getSpaceId())
                .eq(api != null && !api.isBlank(), OntologyAction::getApi, api)
                .orderByAsc(OntologyAction::getId)));
    }

    @PostMapping("/actions/execute")
    @Operation(summary = "执行行为")
    public RestResult<?> executeAction(@RequestBody @Valid OpenApiActionExecuteParam param) {
        requireOpenApiKey();
        authorizationService.requireSpacePermission(param.getSpaceId(),
                AuthorizationService.ResourceType.ACTION, AuthorizationService.Operation.WRITE);
        requireObjectInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifier());
        OntologyActionExecuteParam internal = OntologyActionExecuteParam.builder()
                .ontologyUniqueIdentifier(param.getOntologyUniqueIdentifier())
                .actionApi(param.getActionApi())
                .entityPrimaryKey(param.getEntityPrimaryKey())
                .shardIndex(param.getShardIndex())
                .shardTotal(param.getShardTotal())
                .build();
        return RestResult.ofData(ontologyActionService.executeAction(internal));
    }

    private OntologyMeta requireObjectInSpace(Integer spaceId, String uniqueIdentifier) {
        OntologyMeta object = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId));
        PreconditionUtils.checkArgument(object != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return object;
    }

    private void requireOpenApiKey() {
        var context = UserContextHolder.get();
        if (context == null || !Boolean.TRUE.equals(context.getOpenApi())) {
            throw new BusinessException("该接口只能通过 OpenAPI Key 调用",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
    }
}
