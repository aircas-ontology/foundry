package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "创建角色参数")
public class RoleCreateParam {

    @NotBlank
    @Schema(description = "角色编码", required = true)
    private String roleCode;

    @NotBlank
    @Schema(description = "角色名称", required = true)
    private String roleName;

    @Schema(description = "角色类型，目前仅允许 USER；OPENAPI 角色只能使用预置角色", example = "USER")
    private String roleType = "USER";

    @Schema(description = "权限编码列表")
    private List<String> permissionCodes;
}
