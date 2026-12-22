package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;


import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryDeleteParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkCategory;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkCategoryVO;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkCategoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@Tag(name = "关系分类体系管理")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/link_category")
public class OntologyLinkCategoryController {

    private final OntologyLinkCategoryService ontologyLinkCategoryService;


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @PostMapping
    @Operation(summary = "创建关系分类体系树")
    public RestResult createLinkCategory(@RequestBody @Valid OntologyLinkCategoryCreateParam param) {
        ontologyLinkCategoryService.createCategory(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @PutMapping
    @Operation(summary = "修改关系分类名称、父节点")
    public RestResult updateLinkCategory(@RequestBody @Valid OntologyLinkCategoryUpdateParam param) {
        ontologyLinkCategoryService.updateCategory(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping
    @Operation(summary = "删除关系分类树")
    public RestResult deleteLinkCategory(@RequestBody @Valid OntologyLinkCategoryDeleteParam param) {
        ontologyLinkCategoryService.deleteCategory(param);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/tree")
    @Operation(summary = "查询关系分类体系树")
    public RestResult<OntologyLinkCategoryVO> getLinkCategoryTree(
            @RequestParam(required = true, name = "spaceId")
            @Parameter(description = "对象空间id")
            @SpaceIdVerify Integer spaceId,
            @RequestParam(required = false, name = "ontologyUniqueIdentifierFrom")
            @Parameter(description = "对象唯一标识，选填；传入时返回该对象作为源或目标任意一端关联的关系")
            String ontologyUniqueIdentifierFrom) {
        OntologyLinkCategoryVO res = ontologyLinkCategoryService.getCategoryTree(spaceId, ontologyUniqueIdentifierFrom);
        return RestResult.ofData(res);
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/list")
    @Operation(summary = "查询关系分类列表（扁平结构，不分页）")
    public RestResult<List<OntologyLinkCategory>> getLinkCategoryList(
            @RequestParam(required = true, name = "spaceId")
            @Parameter(description = "对象空间id")
            @SpaceIdVerify Integer spaceId) {
        List<OntologyLinkCategory> res = ontologyLinkCategoryService.getCategoryList(spaceId);
        return RestResult.ofData(res);
    }
}
