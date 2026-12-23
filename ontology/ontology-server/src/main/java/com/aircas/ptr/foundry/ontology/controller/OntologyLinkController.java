package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkDirectionEnum;
import com.aircas.ptr.foundry.ontology.controller.validator.OntologyIdVerify;
import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkGraphVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkObjectsVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyMetaInfoVO;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;



@Tag(name = "对象关系管理")
@RestController
@Validated
@RequestMapping("/link")
public class OntologyLinkController {

    @Resource
    private OntologyLinkGroupService ontologyLinkGroupService;

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("")
    @Operation(summary = "创建对象之间的关系")
    public RestResult createLink(@RequestBody OntologyLinkCreateParam linkCreateParam) {
        ontologyLinkGroupService.createLink(linkCreateParam);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("")
    @Operation(summary = "更新对象关系（名称/api名称/备注）")
    public RestResult updateLink(@RequestBody @Valid OntologyLinkUpdateParam linkUpdateParam) {
        ontologyLinkGroupService.updateLink(linkUpdateParam);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("")
    @Operation(summary = "根据link uniqid查询关系")
    public RestResult<OntologyLinkInfoVO> getLinkByUniqueIdentifier(@RequestParam(required = true, name = "uniqueIdentifier") @Parameter(description = "uniqueIdentifier") String uniqueIdentifier) {
        return RestResult.ofData(ontologyLinkGroupService.getLinkByUniqueIdentifier(uniqueIdentifier));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/objects")
    @Operation(summary = "根据关系id查询关系两侧的对象（对象名称、对象id等）")
    public RestResult<OntologyLinkObjectsVO> getLinkObjectsByUniqueIdentifier(
            @RequestParam(required = true, name = "uniqueIdentifier") @Parameter(description = "关系id（unique_identifier）") String uniqueIdentifier) {
        return RestResult.ofData(ontologyLinkGroupService.getLinkObjectsByUniqueIdentifier(uniqueIdentifier));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/list")
    @Operation(summary = "分页查询空间内的关系，支持按关系名称模糊匹配，返回关系id、关系名称及关系两侧的对象")
    public RestResult<Page<OntologyLinkObjectsVO>> pageGetLinkObjects(@RequestParam(required = true, name = "spaceId") @Parameter(description = "对象空间id") Integer spaceId,
                                                                      @RequestParam(required = false, name = "relationName") @Parameter(description = "关系名称，模糊匹配，不传查全部") String relationName,
                                                                      @RequestParam(required = false, defaultValue = "1") @Parameter(description = "页码，从1开始") Integer pageNum,
                                                                      @RequestParam(required = false, defaultValue = "10") @Parameter(description = "每页条数") Integer pageSize) {
        return RestResult.ofData(ontologyLinkGroupService.pageGetLinkObjects(spaceId, relationName, pageNum, pageSize));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/{linkUniqIdentifier}")
    @Operation(summary = "根据link uniqid删除关系")
    public RestResult deleteLinkByUniqueIdentifier(@PathVariable(required = true, name = "linkUniqIdentifier") String linkUniqIdentifier) {
        ontologyLinkGroupService.deleteLinkByLinkUniqueIdentifier(linkUniqIdentifier);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/ontology_meta")
    @Operation(summary = "查询与对象关联的其他对象")
    public RestResult<List<OntologyMetaInfoVO>> getLinkedOntology(@RequestParam(required = true, name = "ontologyUniqueIdentifier") @Parameter(description = "对象uniqueIdentifier")
                                                                  @OntologyIdVerify String ontologyUniqueIdentifier) {
        return RestResult.ofData(ontologyLinkGroupService.getLinkedOntology(ontologyUniqueIdentifier));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/by_ontology")
    @Operation(summary = "根据对象id查询关系(1跳)")
    public RestResult<List<OntologyLinkInfoVO>> getLinkByOntologyUniqueIdentifier(@RequestParam(required = true, name = "ontologyUniqueIdentifier") @Parameter(description = "对象uniqueIdentifier")
                                                                                  @OntologyIdVerify String ontologyUniqueIdentifier,
                                                                                  @RequestParam(required = false, name = "direction", defaultValue = "ALL") @Parameter(description = "关系方向") OntologyLinkDirectionEnum direction) {
        return RestResult.ofData(ontologyLinkGroupService.getLinksByOntologyUniqueIdentifier(ontologyUniqueIdentifier, direction));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/by_group")
    @Operation(summary = "查询指定空间内分组对象之间的关系（1跳）")
    public RestResult<List<OntologyLinkInfoVO>> getLinkByGroupId(@RequestParam(name = "spaceId") @SpaceIdVerify @Parameter(description = "对象空间id") Integer spaceId,
                                                                 @RequestParam(required = false, name = "groupId") @Parameter(description = "分组id") String groupId) {
        List<OntologyLinkInfoVO> result = ontologyLinkGroupService.getLinksByGroupId(spaceId, groupId);
        return RestResult.ofData(result);
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/by_category")
    @Operation(summary = "按关系分类查询指定空间内的关系列表")
    public RestResult<List<OntologyLinkInfoVO>> getByCategoryId(@RequestParam(name = "spaceId") @SpaceIdVerify @Parameter(description = "对象空间id") Integer spaceId,
                                                                @RequestParam(name = "categoryId", required = false) @Parameter(description = "关系分类id，不传则查询当前空间全部关系") Integer categoryId) {
        return RestResult.ofData(ontologyLinkGroupService.getByCategoryId(spaceId, categoryId));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @GetMapping("/graph")
    @Operation(summary = "查询关系图数据(对象-关系-对象)，需传空间id；传对象id则以该对象为中心返回其关系，不传则返回本空间全部关系图")
    public RestResult<OntologyLinkGraphVO> getLinkGraph(@RequestParam(name = "spaceId") @Parameter(description = "对象空间id") Integer spaceId,
                                                        @RequestParam(required = false, name = "ontologyUniqueIdentifier")
                                                        @Parameter(description = "对象uniqueIdentifier，不传则返回本空间全部关系图") String ontologyUniqueIdentifier) {
        return RestResult.ofData(ontologyLinkGroupService.getLinkGraph(spaceId, ontologyUniqueIdentifier));
    }


}
