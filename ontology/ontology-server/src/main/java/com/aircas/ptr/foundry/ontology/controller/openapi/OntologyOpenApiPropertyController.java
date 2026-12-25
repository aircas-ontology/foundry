package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiPropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 属性接口。属性权限沿用所属对象的读写权限。 */
@Tag(name = "OpenAPI 属性")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiPropertyController {

    private final OntologyOpenApiPropertyService openApiService;

    @GetMapping("/properties")
    @Operation(summary = "查询对象属性摘要")
    public RestResult<?> list(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier) {
        return openApiService.list(spaceId, ontologyUniqueIdentifier);
    }

    @GetMapping("/properties/by-object")
    @Operation(summary = "查询对象属性详情列表")
    public RestResult<?> detailsByObject(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier) {
        return openApiService.detailsByObject(spaceId, ontologyUniqueIdentifier);
    }

    @GetMapping("/properties/detail")
    @Operation(summary = "查询属性详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @PostMapping("/properties")
    @Operation(summary = "创建属性")
    public RestResult<?> create(@RequestBody @Valid OntologyPropertyCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/properties")
    @Operation(summary = "修改属性")
    public RestResult<?> update(@RequestBody @Valid OntologyPropertyUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/properties")
    @Operation(summary = "删除属性")
    public RestResult<?> delete(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }
}
