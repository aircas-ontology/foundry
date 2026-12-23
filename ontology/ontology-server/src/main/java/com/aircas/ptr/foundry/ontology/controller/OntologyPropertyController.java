package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.controller.validator.OntologyIdVerify;
import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.PropertyCategory;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.aircas.ptr.foundry.ontology.service.OntologyPropertyService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "对象属性管理")
@RestController
@RequestMapping("/property")
@RequiredArgsConstructor
@Validated
public class OntologyPropertyController {

    private final OntologyPropertyService ontologyPropertyService;


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("")
    @Operation(summary = "新增单个属性")
    public RestResult createProperty(@RequestBody @Valid OntologyPropertyCreateParam propertyCreateParam) {
        ontologyPropertyService.createProperty(propertyCreateParam);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/batch")
    @Operation(summary = "批量新增属性")
    public RestResult batchCreateProperties(@RequestBody @Valid OntologyPropertyBatchCreateParam param) {
        ontologyPropertyService.batchCreateProperties(param.getProperties());
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("")
    @Operation(summary = "单个更新对象属性",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(schema = @Schema(implementation = OntologyPropertyUpdateParam.class),
                            examples = @ExampleObject(name = "更新属性并赋值元数据（新格式）",
                                    value = "{\"uniqueIdentifier\":\"e0c0040d8f6c4e99abc604d4046decff\",\"displayName\":\"123\",\"dataType\":\"String\","
                                            + "\"storageGroup\":\"main\",\"isPrimaryKey\":false,\"isTitleKey\":false,\"description\":\"\",\"defaultValue\":\"\",\"categoryId\":707,"
                                            + "\"metadata\":{\"元数据\":{\"枚举类\":{\"是否必填\":\"是\"},\"范围类\":{\"取值范围\":\"500\"}}}}"))))
    public RestResult updateProperty(@RequestBody @Valid OntologyPropertyUpdateParam propertyUpdateParam) {
        ontologyPropertyService.updateProperty(propertyUpdateParam);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("/batch")
    @Operation(summary = "批量更新对象属性；properties 为空时只保存子存储分组关联，须在 query 传 ontologyUniqueIdentifier")
    public RestResult batchUpdateProperties(@RequestParam(required = false, name = "ontologyUniqueIdentifier")
                                            @Parameter(description = "对象uniqueIdentifier，properties 为空时必填")
                                            @OntologyIdVerify String ontologyUniqueIdentifier,
                                            @RequestBody @Valid OntologyPropertyBatchUpdateParam param) {
        ontologyPropertyService.batchUpdateProperties(param, ontologyUniqueIdentifier);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/{propertyUniqueIdentifier}")
    @Operation(summary = "删除对象属性")
    public RestResult deleteProperty(@PathVariable(name = "propertyUniqueIdentifier", required = true) String propertyUniqueIdentifier) {
        ontologyPropertyService.deleteProperty(propertyUniqueIdentifier);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/info")
    @Operation(summary = "根据对象identifier查询对象属性列表(用于展示)")
    public RestResult<List<OntologyPropertyInfoVO>> getPropertyInfoByOntologyId(@RequestParam(required = true, name = "ontologyUniqueIdentifier") @Parameter(description = "对象uniqueIdentifier") @OntologyIdVerify String ontologyUniqueIdentifier) {
        return RestResult.ofData(ontologyPropertyService.getPropertyInfoByOntologyId(ontologyUniqueIdentifier));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/detail")
    @Operation(summary = "根据对象identifier查询对象属性详细（用于编辑属性）")
    public RestResult<List<OntologyPropertyDetailVO>> getPropertyDetailByOntologyId(@RequestParam(required = true, name = "ontologyUniqueIdentifier") @Parameter(description = "对象uniqueIdentifier") @OntologyIdVerify String ontologyUniqueIdentifier) {
        return RestResult.ofData(ontologyPropertyService.getPropertyDetailByOntologyId(ontologyUniqueIdentifier));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("")
    @Operation(summary = "根据uniqid查询属性")
    public RestResult<OntologyPropertyDetailVO> getPropertyByUniqueIdentifier(@RequestParam(required = true, name = "uniqueIdentifier") @Parameter(description = "uniqueIdentifier") String uniqueIdentifier) {
        return RestResult.ofData(ontologyPropertyService.getPropertyDetailById(uniqueIdentifier));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/query_list")
    @Operation(summary = "根据uniqid查询属性列表")
    public RestResult<List<OntologyPropertyDetailVO>> getPropertiesByUniqueIdentifier(@RequestBody @Valid List<String> uniqueIdentifiers) {
        return RestResult.ofData(ontologyPropertyService.getPropertiesDetailById(uniqueIdentifiers));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/visibility")
    @Operation(summary = "保存属性可见性")
    public RestResult updatePropertyVisibility(@RequestBody @Valid OntologyPropertyVisibilityUpdateParam param) {
        ontologyPropertyService.updatePropertyVisibility(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/visibility")
    @Operation(summary = "查询属性可见性")
    public RestResult<List<OntologyPropertyVisibilityVO>> getPropertyVisibility(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                                                @Parameter(description = "对象uniqueIdentifier")
                                                                                @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getPropertyVisibility(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/auto_bind_datasource")
    @Operation(summary = "属性自动关联数据源；未指定名称键时自动将主键设为名称键；列类型冲突且实体表已有实例数据的属性不绑定，明细在data.blockedItems中")
    public RestResult<AutoBindDatasourceResultVO> autoBindDatasource(@RequestBody @Valid OntologyIdentifierParam param) {
        return RestResult.ofData(ontologyPropertyService.autoBindDatasource(param.getOntologyIdentifier()));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/notify_build_pipeline")
    @Operation(summary = "通知数据层构建数据管道")
    public RestResult notifyBuildPipeline(@RequestBody @Valid OntologyIdentifierParam param) {
        ontologyPropertyService.notifyBuildPipeline(param.getOntologyIdentifier());
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/storage_group")
    @Operation(summary = "获得属性存储分组")
    public RestResult<List<String>> getStorageGroup(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                    @Parameter(description = "对象uniqueIdentifier")
                                                    @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getStorageGroup(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/category")
    @Operation(summary = "创建属性分类树")
    public RestResult createCategory(@RequestBody @Valid PropertyCategoryCreateParam param) {
        ontologyPropertyService.createCategory(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("/category")
    @Operation(summary = "修改属性分类名称、父节点")
    public RestResult updateCategory(@RequestBody @Valid PropertyCategoryUpdateParam param) {
        ontologyPropertyService.updateCategory(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/category")
    @Operation(summary = "删除属性分类树")
    public RestResult deleteCategory(@RequestBody @Valid PropertyCategoryDeleteParam param) {
        ontologyPropertyService.deleteCategory(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/category")
    @Operation(summary = "查询属性分类体系树")
    public RestResult<PropertyCategoryVO> getCategory(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                      @Parameter(description = "对象uniqueIdentifier")
                                                      @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getCategory(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/metadata_schema")
    @Operation(summary = "创建属性元数据schema")
    public RestResult createMetadataSchema(@RequestBody @Valid PropertyMetadataSchemaCreateParam param) {
        ontologyPropertyService.createMetadataSchema(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("/metadata_schema")
    @Operation(summary = "修改属性元数据schema")
    public RestResult updateMetadataSchema(@RequestBody @Valid PropertyMetadataSchemaUpdateParam param) {
        ontologyPropertyService.updateMetadataSchema(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/metadata_schema")
    @Operation(summary = "删除属性元数据schema")
    public RestResult deleteMetadataSchema(@RequestBody @Valid PropertyMetadataSchemaDeleteParam param) {
        ontologyPropertyService.deleteMetadataSchema(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/metadata_schema")
    @Operation(summary = "查询属性元数据schema")
    public RestResult<JsonNode> getMetadataSchema(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                  @Parameter(description = "对象uniqueIdentifier")
                                                  @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getMetadataSchema(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/metadata_schema/tree")
    @Operation(summary = "查询属性元数据schema树")
    public RestResult<PropertyMetadataSchemaVO> getMetadataSchemaTree(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                                      @Parameter(description = "对象uniqueIdentifier")
                                                                      @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getMetadataSchemaTree(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/by_category")
    @Operation(summary = "按属性分类查询指定空间内的属性列表")
    public RestResult<List<OntologyPropertyInfoVO>> getByCategoryId(@RequestParam(name = "spaceId") @SpaceIdVerify @Parameter(description = "对象空间id") Integer spaceId,
                                                                    @RequestParam(name = "categoryId", required = false) @Parameter(description = "属性分类id，不传则查询当前空间全部属性") Integer categoryId) {
        return RestResult.ofData(ontologyPropertyService.getByCategoryId(spaceId, categoryId));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/category/list")
    @Operation(summary = "查询属性分类列表（扁平结构，不分页）")
    public RestResult<List<PropertyCategory>> getPropertyCategoryList(@RequestParam(required = true, name = "ontologyUniqueIdentifier")
                                                                      @Parameter(description = "对象uniqueIdentifier")
                                                                      @OntologyIdVerify String ontologyUniqueIdentifier) {
        var res = ontologyPropertyService.getPropertyCategoryList(ontologyUniqueIdentifier);
        return RestResult.ofData(res);
    }
}
