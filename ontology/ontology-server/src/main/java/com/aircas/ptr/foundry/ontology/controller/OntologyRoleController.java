package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.RoleCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.RoleUpdateParam;
import com.aircas.ptr.foundry.ontology.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
public class OntologyRoleController {
    private final RoleService roleService;

    @GetMapping
    @Operation(summary = "平台管理员与空间 owner 共用的角色列表；owner 仅可见普通用户的预置空间读写角色")
    public RestResult<?> list(@RequestParam(required = false) String roleType,
                              @RequestParam(required = false) String roleCode,
                              @RequestParam(required = false) String roleName) {
        return RestResult.ofData(roleService.list(roleType, roleCode, roleName));
    }

    @PostMapping
    public RestResult<?> create(@RequestBody @Valid RoleCreateParam param) {
        return RestResult.ofData(roleService.create(param));
    }

    @PutMapping("/{id}")
    public RestResult<?> update(@PathVariable Long id, @RequestBody @Valid RoleUpdateParam param) {
        return RestResult.ofData(roleService.update(id, param));
    }

    @DeleteMapping("/{id}")
    public RestResult<?> delete(@PathVariable Long id) {
        roleService.delete(id);
        return RestResult.success();
    }
}
