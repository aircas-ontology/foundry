package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "修改角色参数")
public class RoleUpdateParam {

    @NotBlank
    @Schema(description = "角色名称", required = true)
    private String roleName;

    @Schema(description = "权限编码列表")
    private List<String> permissionCodes;
}
