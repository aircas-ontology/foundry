package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiRelationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** OpenAPI 关系接口。 */
@Tag(name = "OpenAPI 关系")
@RestController
@RequestMapping("/openapi/v1")
@RequiredArgsConstructor
public class OntologyOpenApiRelationController {

    private final OntologyOpenApiRelationService openApiService;

    @GetMapping("/links")
    @Operation(summary = "查询对象参与的关系")
    public RestResult<?> byObject(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                  @RequestParam(defaultValue = "ALL") String direction) {
        return openApiService.byObject(spaceId, ontologyUniqueIdentifier, direction);
    }

    @GetMapping("/links/detail")
    @Operation(summary = "查询关系详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @GetMapping("/links/page")
    @Operation(summary = "分页查询空间关系")
    public RestResult<?> page(@RequestParam Integer spaceId, @RequestParam(required = false) String relationName,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.page(spaceId, relationName, pageNum, pageSize);
    }

    @PostMapping("/links")
    @Operation(summary = "创建关系")
    public RestResult<?> create(@RequestBody @Valid OntologyLinkCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/links")
    @Operation(summary = "修改关系")
    public RestResult<?> update(@RequestBody @Valid OntologyLinkUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/links")
    @Operation(summary = "删除关系")
    public RestResult<?> delete(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }
}
