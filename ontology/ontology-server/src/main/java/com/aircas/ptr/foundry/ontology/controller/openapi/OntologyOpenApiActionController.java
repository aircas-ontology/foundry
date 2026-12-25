package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.ActionCreateOrUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiActionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 行为接口。 */
@Tag(name = "OpenAPI 行为")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiActionController {

    private final OntologyOpenApiActionService openApiService;

    @GetMapping("/actions")
    @Operation(summary = "查询空间行为列表")
    public RestResult<?> list(@RequestParam Integer spaceId, @RequestParam(required = false) String api,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize) {
        com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam query = new com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam();
        query.setSpaceId(spaceId);
        return openApiService.list(query, api, pageNum, pageSize);
    }

    @GetMapping("/actions/detail")
    @Operation(summary = "查询行为详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam String actionApi) {
        return openApiService.detail(spaceId, actionApi);
    }

    @PostMapping("/actions")
    @Operation(summary = "创建行为")
    public RestResult<?> create(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/actions")
    @Operation(summary = "修改行为")
    public RestResult<?> update(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/actions")
    @Operation(summary = "删除行为")
    public RestResult<?> delete(@RequestParam Integer spaceId, @RequestParam String actionApi) {
        return openApiService.delete(spaceId, actionApi);
    }

    @PostMapping("/actions/execute")
    @Operation(summary = "执行行为")
    public RestResult<?> execute(@RequestBody @Valid OpenApiActionExecuteParam param) {
        return openApiService.execute(param);
    }
}
