package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "角色权限管理")
@RestController
@RequestMapping("/admin/permissions")
@RequiredArgsConstructor
public class OntologyPermissionController {

    private final RoleService roleService;

    @GetMapping
    @Operation(summary = "查询权限定义列表")
    public RestResult<?> listPermissions() {
        return RestResult.ofData(roleService.listPermissions());
    }
}
