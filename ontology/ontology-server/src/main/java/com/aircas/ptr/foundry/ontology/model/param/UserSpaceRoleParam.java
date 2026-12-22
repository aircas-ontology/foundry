package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "用户空间角色绑定参数")
public class UserSpaceRoleParam {

    @Schema(description = "空间 ID；PLATFORM_ADMIN 等全局角色可为空")
    private Integer spaceId;

    @NotBlank
    @Schema(description = "角色编码", required = true)
    private String roleCode;
}
