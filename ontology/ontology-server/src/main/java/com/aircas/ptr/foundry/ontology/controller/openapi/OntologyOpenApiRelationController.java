package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.IdentifierVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkObjectsVO;
import com.aircas.ptr.foundry.ontology.model.vo.PageResult;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiRelationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** OpenAPI 关系接口。 */
@Tag(name = "OpenAPI 关系")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiRelationController {

    private final OntologyOpenApiRelationService openApiService;

    @GetMapping("/links")
    @Operation(operationId = "listObjectLinks", summary = "查询对象参与的关系")
    public RestResult<List<OntologyLinkInfoVO>> byObject(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                                         @RequestParam(defaultValue = "ALL") String direction) {
        return openApiService.byObject(spaceId, ontologyUniqueIdentifier, direction);
    }

    @GetMapping("/links/detail")
    @Operation(operationId = "getLinkDetail", summary = "查询关系详情")
    public RestResult<OntologyLinkInfoVO> detail(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @GetMapping("/links/page")
    @Operation(operationId = "listLinks", summary = "分页查询空间关系")
    public RestResult<PageResult<OntologyLinkObjectsVO>> page(@RequestParam Integer spaceId, @RequestParam(required = false) String relationName,
                                                              @RequestParam(defaultValue = "1") Integer pageNum,
                                                              @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.page(spaceId, relationName, pageNum, pageSize);
    }

    @PostMapping("/links")
    @Operation(operationId = "createLink", summary = "创建关系")
    public RestResult<IdentifierVO> create(@RequestBody @Valid OntologyLinkCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/links")
    @Operation(operationId = "updateLink", summary = "修改关系")
    public RestResult<Void> update(@RequestBody @Valid OntologyLinkUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/links")
    @Operation(operationId = "deleteLink", summary = "删除关系")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @RequestParam String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }
}
