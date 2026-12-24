package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserPasswordParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserUpdateParam;
import com.aircas.ptr.foundry.ontology.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@Validated
public class OntologyUserAdminController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "查询用户列表")
    public RestResult<?> list(@RequestParam(required = false) String username,
                              @RequestParam(required = false) String userType,
                              @RequestParam(required = false) Integer spaceId,
                              @RequestParam(required = false) String roleCode) {
        return RestResult.ofData(userService.adminList(username, userType, spaceId, roleCode));
    }

    @GetMapping("/assignable-roles")
    @Operation(summary = "兼容旧版角色选择入口；新页面统一使用 GET /admin/roles 并传 roleType")
    public RestResult<?> assignableRoles(@RequestParam(defaultValue = "SYSTEM_USER") String userType) {
        return RestResult.ofData(userService.assignableRoles(userType));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情；有权查看时返回 OpenAPI Key")
    public RestResult<?> detail(@PathVariable Integer userId) {
        return RestResult.ofData(userService.adminDetail(userId));
    }

    @PostMapping
    @Operation(summary = "创建用户")
    public RestResult<?> create(@RequestBody @Valid AdminUserCreateParam param) {
        return RestResult.ofData(userService.adminCreate(param));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "修改用户")
    public RestResult<?> update(@PathVariable Integer userId,
                                @RequestBody @Valid AdminUserUpdateParam param) {
        userService.adminUpdate(userId, param);
        return RestResult.success();
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户")
    public RestResult<?> delete(@PathVariable Integer userId) {
        userService.adminDelete(userId);
        return RestResult.success();
    }

    @PutMapping("/{userId}/password")
    @Operation(summary = "重置用户密码")
    public RestResult<?> resetPassword(@PathVariable Integer userId,
                                       @RequestBody @Valid AdminUserPasswordParam param) {
        userService.resetPassword(userId, param);
        return RestResult.success();
    }
}
