package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "管理员重置用户密码参数")
public class AdminUserPasswordParam {

    @NotBlank
    @Schema(description = "新密码")
    private String password;
}
