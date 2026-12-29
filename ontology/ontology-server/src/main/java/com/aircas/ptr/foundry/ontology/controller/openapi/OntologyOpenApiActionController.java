package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.ActionCreateOrUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.vo.PageResult;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiActionService;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.ActionDetailSummary;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.ActionSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 行为接口。 */
@Tag(name = "OpenAPI 行为")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiActionController {

    private final OntologyOpenApiActionService openApiService;

    @GetMapping("/actions")
    @Operation(operationId = "listActions", summary = "查询空间行为列表")
    public RestResult<PageResult<ActionSummary>> list(@RequestParam Integer spaceId, @RequestParam(required = false) String api,
                                                      @RequestParam(defaultValue = "1") Integer pageNum,
                                                      @RequestParam(defaultValue = "20") Integer pageSize) {
        OpenApiSpaceQueryParam query = new OpenApiSpaceQueryParam();
        query.setSpaceId(spaceId);
        return openApiService.list(query, api, pageNum, pageSize);
    }

    @GetMapping("/actions/detail")
    @Operation(operationId = "getActionDetail", summary = "查询行为详情")
    public RestResult<ActionDetailSummary> detail(@RequestParam Integer spaceId, @RequestParam String actionApi) {
        return openApiService.detail(spaceId, actionApi);
    }

    @PostMapping("/actions")
    @Operation(operationId = "createAction", summary = "创建行为")
    public RestResult<Void> create(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/actions")
    @Operation(operationId = "updateAction", summary = "修改行为")
    public RestResult<Void> update(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/actions")
    @Operation(operationId = "deleteAction", summary = "删除行为")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @RequestParam String actionApi) {
        return openApiService.delete(spaceId, actionApi);
    }

    @PostMapping("/actions/execute")
    @Operation(operationId = "executeAction", summary = "执行行为")
    public RestResult<String> execute(@RequestBody @Valid OpenApiActionExecuteParam param) {
        return openApiService.execute(param);
    }
}
