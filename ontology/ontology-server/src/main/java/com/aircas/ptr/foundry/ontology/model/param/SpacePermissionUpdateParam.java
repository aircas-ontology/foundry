package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "更新空间用户角色参数")
public class SpacePermissionUpdateParam {

    @NotBlank
    @Schema(description = "角色编码", required = true)
    private String roleCode;
}
