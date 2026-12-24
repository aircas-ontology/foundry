package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** OpenAPI 对外白名单入口：接收和校验请求参数，业务处理交给 OntologyOpenApiService。 */
@Tag(name = "OpenAPI")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
@Validated
public class OntologyOpenApiController {

    private final OntologyOpenApiService openApiService;

    @GetMapping("/objects")
    @Operation(summary = "查询空间对象列表")
    public RestResult<?> listObjects(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                     @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.listObjects(param, pageNum, pageSize);
    }

    @GetMapping("/objects/detail")
    @Operation(summary = "查询对象详情")
    public RestResult<?> getObject(@RequestParam Integer spaceId,
                                   @RequestParam String uniqueIdentifier) {
        return openApiService.getObject(spaceId, uniqueIdentifier);
    }

    @PostMapping("/objects")
    @Operation(summary = "创建对象")
    public RestResult<?> createObject(@RequestBody @Valid OpenApiObjectCreateParam param) {
        return openApiService.createObject(param);
    }

    @DeleteMapping("/objects")
    @Operation(summary = "删除对象")
    public RestResult<?> deleteObject(@RequestParam Integer spaceId,
                                      @RequestParam String uniqueIdentifier) {
        return openApiService.deleteObject(spaceId, uniqueIdentifier);
    }

    @GetMapping("/functions")
    @Operation(summary = "查询空间函数列表")
    public RestResult<?> listFunctions(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                       @RequestParam(required = false) String api,
                                       @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.listFunctions(param, api, pageNum, pageSize);
    }

    @GetMapping("/functions/detail")
    @Operation(summary = "查询函数安全详情及执行参数")
    public RestResult<?> functionDetail(@RequestParam Integer spaceId,
                                        @RequestParam @NotBlank String functionApi,
                                        @RequestParam @NotBlank String version) {
        return openApiService.functionDetail(spaceId, functionApi, version);
    }

    @GetMapping("/functions/versions")
    @Operation(summary = "查询函数版本")
    public RestResult<?> functionVersions(@RequestParam Integer spaceId,
                                          @RequestParam @NotBlank String functionApi) {
        return openApiService.functionVersions(spaceId, functionApi);
    }

    @PostMapping("/functions/execute")
    @Operation(summary = "执行函数")
    public RestResult<?> executeFunction(@RequestBody @Valid OpenApiFunctionExecuteParam param) {
        return openApiService.executeFunction(param);
    }

    @GetMapping("/actions")
    @Operation(summary = "查询空间行为列表")
    public RestResult<?> listActions(@Valid @ModelAttribute OpenApiSpaceQueryParam param,
                                     @RequestParam(required = false) String api,
                                     @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.listActions(param, api, pageNum, pageSize);
    }

    @GetMapping("/actions/detail")
    @Operation(summary = "查询行为安全详情")
    public RestResult<?> actionDetail(@RequestParam Integer spaceId,
                                      @RequestParam @NotBlank String actionApi) {
        return openApiService.actionDetail(spaceId, actionApi);
    }

    @PostMapping("/actions/execute")
    @Operation(summary = "执行行为")
    public RestResult<?> executeAction(@RequestBody @Valid OpenApiActionExecuteParam param) {
        return openApiService.executeAction(param);
    }

    @GetMapping("/spaces")
    @Operation(summary = "查询有空间读取权限的空间或主题")
    public RestResult<?> spaces(@RequestParam(required = false) Integer type,
                                @RequestParam(required = false) String name) {
        return openApiService.spaces(type, name);
    }

    @GetMapping("/spaces/{spaceId}/groups")
    @Operation(summary = "查询空间对象分组")
    public RestResult<?> groups(@PathVariable Integer spaceId) {
        return openApiService.groups(spaceId);
    }

    @GetMapping("/spaces/{spaceId}/categories")
    @Operation(summary = "查询空间对象分类树")
    public RestResult<?> categories(@PathVariable Integer spaceId) {
        return openApiService.categories(spaceId);
    }

    @GetMapping("/objects/search")
    @Operation(summary = "在指定空间搜索对象")
    public RestResult<?> searchObjects(@RequestParam Integer spaceId,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.searchObjects(spaceId, keyword, pageNum, pageSize);
    }

    @GetMapping("/properties")
    @Operation(summary = "查询对象属性摘要")
    public RestResult<?> properties(@RequestParam Integer spaceId,
                                    @RequestParam @NotBlank String ontologyUniqueIdentifier) {
        return openApiService.properties(spaceId, ontologyUniqueIdentifier);
    }

    @GetMapping("/properties/detail")
    @Operation(summary = "查询属性详情，不包含数据源表和列信息")
    public RestResult<?> propertyDetail(@RequestParam Integer spaceId,
                                        @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.propertyDetail(spaceId, uniqueIdentifier);
    }

    @GetMapping("/instances")
    @Operation(summary = "分页搜索对象实例，仅返回可见主属性")
    public RestResult<?> instances(@RequestParam Integer spaceId,
                                   @RequestParam @NotBlank String ontologyUniqueIdentifier,
                                   @RequestParam(required = false) String propertyName,
                                   @RequestParam(required = false) String propertyValue,
                                   @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.instances(spaceId, ontologyUniqueIdentifier,
                propertyName, propertyValue, pageNum, pageSize);
    }

    @GetMapping("/instances/detail")
    @Operation(summary = "按主键查询实例可见属性详情")
    public RestResult<?> instanceDetail(@RequestParam Integer spaceId,
                                        @RequestParam @NotBlank String ontologyUniqueIdentifier,
                                        @RequestParam @NotBlank String entityPrimaryKey) {
        return openApiService.instanceDetail(spaceId, ontologyUniqueIdentifier, entityPrimaryKey);
    }

    @GetMapping("/links")
    @Operation(summary = "查询对象参与的关系")
    public RestResult<?> links(@RequestParam Integer spaceId,
                               @RequestParam @NotBlank String ontologyUniqueIdentifier,
                               @RequestParam(defaultValue = "ALL") String direction) {
        return openApiService.links(spaceId, ontologyUniqueIdentifier, direction);
    }

    @GetMapping("/links/detail")
    @Operation(summary = "按唯一标识查询关系详情")
    public RestResult<?> linkDetail(@RequestParam Integer spaceId,
                                    @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.linkDetail(spaceId, uniqueIdentifier);
    }

    @GetMapping("/links/page")
    @Operation(summary = "分页查询空间内的关系")
    public RestResult<?> pageLinks(@RequestParam Integer spaceId,
                                   @RequestParam(required = false) String relationName,
                                   @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
        return openApiService.pageLinks(spaceId, relationName, pageNum, pageSize);
    }

    @GetMapping("/search")
    @Operation(summary = "按实际资源读权限进行全局检索")
    public RestResult<?> globalSearch(@RequestParam @NotBlank String keyword,
                                      @RequestParam(required = false) @Min(1) @Max(5) Integer searchType,
                                      @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size) {
        return openApiService.globalSearch(keyword, searchType, size);
    }
}
