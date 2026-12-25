package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectUpdateParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiObjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 对象及对象实例查询接口。 */
@Tag(name = "OpenAPI 对象")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiObjectController {

    private final OntologyOpenApiObjectService openApiService;

    @GetMapping("/spaces")
    @Operation(summary = "查询可访问空间")
    public RestResult<?> spaces(@RequestParam(required = false) Integer type,
                                @RequestParam(required = false) String name) {
        return openApiService.spaces(type, name);
    }

    @GetMapping("/search")
    @Operation(summary = "按资源读取权限进行全局检索")
    public RestResult<?> globalSearch(@RequestParam String keyword,
                                      @RequestParam(required = false) Integer searchType,
                                      @RequestParam(defaultValue = "20") Integer size) {
        return openApiService.globalSearch(keyword, searchType, size);
    }

    @GetMapping("/objects")
    @Operation(summary = "查询空间对象列表")
    public RestResult<?> list(@RequestParam @NotNull Integer spaceId,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize) {
        com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam query = new com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam();
        query.setSpaceId(spaceId);
        return openApiService.list(query, pageNum, pageSize);
    }

    @GetMapping("/objects/detail")
    @Operation(summary = "查询对象详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @PostMapping("/objects")
    @Operation(summary = "创建对象")
    public RestResult<?> create(@RequestBody @Valid OpenApiObjectCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/objects")
    @Operation(summary = "修改对象")
    public RestResult<?> update(@RequestBody @Valid OpenApiObjectUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/objects")
    @Operation(summary = "删除对象")
    public RestResult<?> delete(@RequestParam Integer spaceId, @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }

    @GetMapping("/objects/search")
    @Operation(summary = "搜索对象")
    public RestResult<?> search(@RequestParam Integer spaceId, @RequestParam(required = false) String keyword,
                                @RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.search(spaceId, keyword, pageNum, pageSize);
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

    @GetMapping("/instances")
    @Operation(summary = "分页查询对象实例")
    public RestResult<?> instances(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                   @RequestParam(required = false) String propertyName,
                                   @RequestParam(required = false) String propertyValue,
                                   @RequestParam(defaultValue = "1") Integer pageNum,
                                   @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.instances(spaceId, ontologyUniqueIdentifier, propertyName, propertyValue, pageNum, pageSize);
    }

    @GetMapping("/instances/detail")
    @Operation(summary = "查询对象实例详情")
    public RestResult<?> instanceDetail(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                        @RequestParam String entityPrimaryKey) {
        return openApiService.instanceDetail(spaceId, ontologyUniqueIdentifier, entityPrimaryKey);
    }
}
