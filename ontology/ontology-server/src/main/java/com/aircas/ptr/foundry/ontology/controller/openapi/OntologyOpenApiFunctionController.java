package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.FunctionCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionListQueryParam;
import com.aircas.ptr.foundry.ontology.model.param.FunctionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.vo.FunctionInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.PageResult;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.FunctionDetailSummary;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.FunctionSummary;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiFunctionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** OpenAPI 函数接口。函数保存会在业务保存前自动解析脚本参数。 */
@Tag(name = "OpenAPI 函数")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiFunctionController {

    private final OntologyOpenApiFunctionService openApiService;

    @GetMapping("/functions")
    @Operation(operationId = "listFunctions", summary = "查询函数列表")
    public RestResult<PageResult<FunctionSummary>> list(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                                        @RequestParam(required = false) String api,
                                                        @RequestParam(defaultValue = "1") Integer pageNum,
                                                        @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.list(param, api, pageNum, pageSize);
    }

    @GetMapping("/functions/list")
    @Operation(operationId = "listFunctionsByCondition", summary = "按函数条件查询列表")
    public RestResult<PageResult<FunctionInfoVO>> listByCondition(@Valid @ModelAttribute FunctionListQueryParam param) {
        return openApiService.listByCondition(param);
    }

    @GetMapping("/functions/detail")
    @Operation(operationId = "getFunctionDetail", summary = "查询函数详情")
    public RestResult<FunctionDetailSummary> detail(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                                    @RequestParam String version) {
        return openApiService.detail(spaceId, functionApi, version);
    }

    @GetMapping("/functions/versions")
    @Operation(operationId = "listFunctionVersions", summary = "查询函数版本")
    public RestResult<List<String>> versions(@RequestParam Integer spaceId, @RequestParam String functionApi) {
        return openApiService.versions(spaceId, functionApi);
    }

    @PostMapping("/functions")
    @Operation(operationId = "createFunction", summary = "创建函数并解析脚本参数")
    public RestResult<Void> create(@RequestBody @Valid FunctionCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/functions")
    @Operation(operationId = "updateFunction", summary = "修改函数并解析脚本参数")
    public RestResult<Void> update(@RequestBody @Valid FunctionUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/functions")
    @Operation(operationId = "deleteFunction", summary = "删除函数版本")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                   @RequestParam String version) {
        return openApiService.delete(spaceId, functionApi, version);
    }

    @PostMapping("/functions/publish")
    @Operation(operationId = "publishFunction", summary = "发布函数")
    public RestResult<Void> publish(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                    @RequestParam String version) {
        return openApiService.publish(spaceId, functionApi, version);
    }

    @PostMapping("/functions/unpublish")
    @Operation(operationId = "unpublishFunction", summary = "下线函数")
    public RestResult<Void> unpublish(@RequestParam Integer spaceId, @RequestParam String functionApi,
                                      @RequestParam String version) {
        return openApiService.unpublish(spaceId, functionApi, version);
    }

    @PostMapping("/functions/execute")
    @Operation(operationId = "executeFunction", summary = "执行函数")
    public RestResult<String> execute(@RequestBody @Valid OpenApiFunctionExecuteParam param) {
        return openApiService.execute(param);
    }
}
