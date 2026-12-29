package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiMetaUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.vo.EntityInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;
import com.aircas.ptr.foundry.ontology.model.vo.IdentifierVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyCategoryVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyGroupInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.PageResult;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.InstanceDetailSummary;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiBaseService.MetaSummary;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiMetaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** OpenAPI 对象及对象实例查询接口。 */
@Tag(name = "OpenAPI 对象")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiMetaController {

    private final OntologyOpenApiMetaService openApiService;

    @GetMapping("/spaces")
    @Operation(operationId = "listSpaces", summary = "查询可访问空间")
    public RestResult<List<OntologySpaceVO>> spaces(@RequestParam(required = false) Integer type,
                                                    @RequestParam(required = false) String name) {
        return openApiService.spaces(type, name);
    }

    @GetMapping("/search")
    @Operation(operationId = "globalSearch", summary = "按资源读取权限进行全局检索")
    public RestResult<List<GlobalSearchHitVO>> globalSearch(@RequestParam String keyword,
                                                            @RequestParam(required = false) Integer searchType,
                                                            @RequestParam(defaultValue = "20") Integer size) {
        return openApiService.globalSearch(keyword, searchType, size);
    }

    @GetMapping("/meta")
    @Operation(operationId = "listMetas", summary = "查询空间对象列表")
    public RestResult<PageResult<MetaSummary>> list(@RequestParam @NotNull Integer spaceId,
                                                    @RequestParam(defaultValue = "1") Integer pageNum,
                                                    @RequestParam(defaultValue = "20") Integer pageSize) {
        OpenApiSpaceQueryParam query = new OpenApiSpaceQueryParam();
        query.setSpaceId(spaceId);
        return openApiService.list(query, pageNum, pageSize);
    }

    @GetMapping("/meta/detail")
    @Operation(operationId = "getMetaDetail", summary = "查询对象详情")
    public RestResult<OntologyMeta> detail(@RequestParam Integer spaceId, @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.detail(spaceId, uniqueIdentifier);
    }

    @PostMapping("/meta")
    @Operation(operationId = "createMeta", summary = "创建对象")
    public RestResult<IdentifierVO> create(@RequestBody @Valid OpenApiMetaCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping("/meta")
    @Operation(operationId = "updateMeta", summary = "修改对象")
    public RestResult<Void> update(@RequestBody @Valid OpenApiMetaUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/meta")
    @Operation(operationId = "deleteMeta", summary = "删除对象")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @RequestParam @NotBlank String uniqueIdentifier) {
        return openApiService.delete(spaceId, uniqueIdentifier);
    }

    @GetMapping("/meta/search")
    @Operation(operationId = "searchMetas", summary = "搜索对象")
    public RestResult<PageResult<MetaSummary>> search(@RequestParam Integer spaceId, @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") Integer pageNum,
                                                      @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.search(spaceId, keyword, pageNum, pageSize);
    }

    @GetMapping("/spaces/{spaceId}/groups")
    @Operation(operationId = "listSpaceGroups", summary = "查询空间对象分组")
    public RestResult<List<OntologyGroupInfoVO>> groups(@PathVariable Integer spaceId) {
        return openApiService.groups(spaceId);
    }

    @GetMapping("/spaces/{spaceId}/categories")
    @Operation(operationId = "listSpaceCategories", summary = "查询空间对象分类树")
    public RestResult<OntologyCategoryVO> categories(@PathVariable Integer spaceId) {
        return openApiService.categories(spaceId);
    }

    @GetMapping("/instances")
    @Operation(operationId = "listInstances", summary = "分页查询对象实例")
    public RestResult<PageResult<EntityInfoVO>> instances(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                                          @RequestParam(required = false) String propertyName,
                                                          @RequestParam(required = false) String propertyValue,
                                                          @RequestParam(defaultValue = "1") Integer pageNum,
                                                          @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.instances(spaceId, ontologyUniqueIdentifier, propertyName, propertyValue, pageNum, pageSize);
    }

    @GetMapping("/instances/detail")
    @Operation(operationId = "getInstanceDetail", summary = "查询对象实例详情")
    public RestResult<InstanceDetailSummary> instanceDetail(@RequestParam Integer spaceId, @RequestParam String ontologyUniqueIdentifier,
                                                            @RequestParam String entityPrimaryKey) {
        return openApiService.instanceDetail(spaceId, ontologyUniqueIdentifier, entityPrimaryKey);
    }
}
