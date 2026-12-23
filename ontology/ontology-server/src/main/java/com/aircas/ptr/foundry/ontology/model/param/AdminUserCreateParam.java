package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "管理员创建用户参数")
public class AdminUserCreateParam {

    @Schema(description = "用户名；SYSTEM_USER 必填，OPENAPI_USER 可不传，由后端生成")
    private String username;

    @Schema(description = "密码；SYSTEM_USER 必填，OPENAPI_USER 不填")
    private String password;

    @Schema(description = "用户类型：SYSTEM_USER / OPENAPI_USER", example = "SYSTEM_USER")
    private String userType = "SYSTEM_USER";

    @Schema(description = "头像")
    private String picture;

    @Schema(description = "空间-角色绑定，可绑定多个空间")
    private List<@Valid UserSpaceRoleParam> spaceRoles;
}
