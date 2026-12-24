package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.SpacePermissionUpdateParam;
import com.aircas.ptr.foundry.ontology.service.SpacePermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "空间权限管理")
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
@Validated
public class OntologySpacePermissionController {

    private final SpacePermissionService permissionService;

    @GetMapping("/spaces")
    @Operation(summary = "按空间条件查询当前用户可管理的空间")
    public RestResult<?> listManagedSpaces(@RequestParam(required = false) Integer spaceId,
                                           @RequestParam(required = false) String displayName,
                                           @RequestParam(required = false) String apiName,
                                           @RequestParam(required = false) Integer type) {
        return RestResult.ofData(permissionService.listManagedSpaces(spaceId, displayName, apiName, type));
    }

    @GetMapping("/spaces/{spaceId}/my-permission")
    @Operation(summary = "查询当前用户在空间中的生效权限")
    public RestResult<?> getCurrentPermission(@PathVariable Integer spaceId) {
        return RestResult.ofData(permissionService.getCurrentPermission(spaceId));
    }

    @GetMapping("/spaces/{spaceId}/users")
    @Operation(summary = "查询空间用户权限")
    public RestResult<?> listSpaceUsers(@PathVariable Integer spaceId,
                                        @RequestParam(required = false) String username,
                                        @RequestParam(required = false) String userType,
                                        @RequestParam(required = false) String roleCode) {
        return RestResult.ofData(permissionService.listSpaceUsers(spaceId, username, userType, roleCode));
    }

    @GetMapping("/spaces/{spaceId}/users/{userId}")
    @Operation(summary = "查询空间用户权限详情")
    public RestResult<?> getPermission(@PathVariable Integer spaceId, @PathVariable Integer userId) {
        return RestResult.ofData(permissionService.getPermission(spaceId, userId));
    }

    @PutMapping("/spaces/{spaceId}/users/{userId}")
    @Operation(summary = "更新空间用户权限")
    public RestResult<?> updatePermission(@PathVariable Integer spaceId,
                                          @PathVariable Integer userId,
                                          @RequestBody @Valid SpacePermissionUpdateParam param) {
        permissionService.updatePermission(spaceId, userId, param);
        return RestResult.success();
    }

    @DeleteMapping("/spaces/{spaceId}/users/{userId}")
    @Operation(summary = "删除空间用户权限")
    public RestResult<?> deletePermission(@PathVariable Integer spaceId, @PathVariable Integer userId) {
        permissionService.deletePermission(spaceId, userId);
        return RestResult.success();
    }
}
