package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.FunctionCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionListQueryParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiFunctionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 函数接口。函数保存会在业务保存前自动解析脚本参数。 */
@Tag(name = "OpenAPI 函数")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiFunctionController {

    private final OntologyOpenApiFunctionService openApiService;

    @GetMapping("/functions")
    @Operation(summary = "查询函数列表")
    public RestResult<?> list(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                              @RequestParam(required = false) String api,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.list(param, api, pageNum, pageSize);
    }

    @GetMapping("/functions/list")
    @Operation(summary = "按函数条件查询列表")
    public RestResult<?> listByCondition(@Valid @ModelAttribute FunctionListQueryParam param) {
        return openApiService.listByCondition(param);
    }

    @GetMapping("/functions/detail")
    @Operation(summary = "查询函数详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                @RequestParam String version) {
        return openApiService.detail(spaceId, functionApi, version);
    }

    @GetMapping("/functions/versions")
    @Operation(summary = "查询函数版本")
    public RestResult<?> versions(@RequestParam Integer spaceId, @RequestParam String functionApi) {
        return openApiService.versions(spaceId, functionApi);
    }

    @PostMapping("/functions")
    @Operation(summary = "创建函数并解析脚本参数")
    public RestResult<?> create(@RequestBody @Valid FunctionCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/functions")
    @Operation(summary = "修改函数并解析脚本参数")
    public RestResult<?> update(@RequestBody @Valid FunctionUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/functions")
    @Operation(summary = "删除函数版本")
    public RestResult<?> delete(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                @RequestParam String version) {
        return openApiService.delete(spaceId, functionApi, version);
    }

    @PostMapping("/functions/publish")
    @Operation(summary = "发布函数")
    public RestResult<?> publish(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                 @RequestParam String version) {
        return openApiService.publish(spaceId, functionApi, version);
    }

    @PostMapping("/functions/unpublish")
    @Operation(summary = "下线函数")
    public RestResult<?> unpublish(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                   @RequestParam String version) {
        return openApiService.unpublish(spaceId, functionApi, version);
    }

    @PostMapping("/functions/execute")
    @Operation(summary = "执行函数")
    public RestResult<?> execute(@RequestBody @Valid OpenApiFunctionExecuteParam param) {
        return openApiService.execute(param);
    }
}
