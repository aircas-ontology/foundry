package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyPropertyDetailVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyPropertyInfoVO;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiPropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** OpenAPI 属性接口。属性权限沿用所属对象的读写权限。 */
@Tag(name = "OpenAPI 属性")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiPropertyController {

    private final OntologyOpenApiPropertyService openApiService;

    @GetMapping("/properties")
    @Operation(operationId = "listProperties", summary = "查询对象属性摘要")
    public RestResult<List<OntologyPropertyInfoVO>> list(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier) {
        return openApiService.list(spaceId, ontologyUniqueIdentifier);
    }

    @GetMapping("/properties/by-object")
    @Operation(operationId = "listPropertyDetails", summary = "查询对象属性详情列表")
    public RestResult<List<OntologyPropertyDetailVO>> detailsByObject(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier) {
        return openApiService.detailsByObject(spaceId, ontologyUniqueIdentifier);
    }

    @GetMapping("/properties/detail")
    @Operation(operationId = "getPropertyDetail", summary = "查询属性详情")
    public RestResult<OntologyPropertyDetailVO> detail(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @PostMapping("/properties")
    @Operation(operationId = "createProperty", summary = "创建属性")
    public RestResult<Void> create(@RequestBody @Valid OntologyPropertyCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/properties")
    @Operation(operationId = "updateProperty", summary = "修改属性")
    public RestResult<Void> update(@RequestBody @Valid OntologyPropertyUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/properties")
    @Operation(operationId = "deleteProperty", summary = "删除属性")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }
}
