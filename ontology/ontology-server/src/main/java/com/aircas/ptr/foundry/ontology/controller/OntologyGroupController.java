package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.controller.validator.GroupIdVerify;
import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.param.OntologyGroupCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyGroupUpdatedParam;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyGroupInfoVO;
import com.aircas.ptr.foundry.ontology.service.OntologyGroupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;



@Tag(name = "对象分组管理")
@RestController
@Validated
@RequestMapping("/group")
public class OntologyGroupController {

    @Resource
    private OntologyGroupService ontologyGroupService;


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("")
    @Operation(summary = "新增对象分组")
    public RestResult createGroup(@RequestBody @Valid OntologyGroupCreateParam param) {
        ontologyGroupService.createGroup(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("")
    @Operation(summary = "编辑对象分组")
    public RestResult updateGroup(@RequestBody @Valid OntologyGroupUpdatedParam param) {
        ontologyGroupService.updateGroup(param);
        return RestResult.success();
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/{groupId}")
    @Operation(summary = "删除对象分组")
    public RestResult deleteGroupById(@PathVariable(required = true, name = "groupId") @GroupIdVerify String groupId) {
        ontologyGroupService.deleteGroupById(groupId);
        return RestResult.success();
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/search")
    @Operation(summary = "在指定空间内按关键字检索对象分组")
    public RestResult<List<OntologyGroupInfoVO>> searchOntologyGroups(
            @RequestParam(name = "spaceId") @SpaceIdVerify @Parameter(description = "对象空间id") Integer spaceId,
            @RequestParam(required = false, name = "keyword") String keyword) {
        return RestResult.ofData(ontologyGroupService.searchByKeyword(spaceId, keyword));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping
    @Operation(summary = "根据groupId查询分组")
    public RestResult<OntologyGroupInfoVO> getGroupById(@RequestParam(required = true, name = "groupId") String groupId) {
        return RestResult.ofData(ontologyGroupService.getGroupById(groupId));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/space")
    @Operation(summary = "根据空间id查询分组")
    public RestResult<List<OntologyGroupInfoVO>> getGroupBySpaceId(@RequestParam(required = true, name = "spaceId") Integer spaceId) {
        return RestResult.ofData(ontologyGroupService.getGroupBySpaceId(spaceId));
    }

}
