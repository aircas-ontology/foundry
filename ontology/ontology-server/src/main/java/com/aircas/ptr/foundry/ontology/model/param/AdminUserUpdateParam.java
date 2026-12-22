package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "管理员修改用户参数")
public class AdminUserUpdateParam {

    @Schema(description = "用户头像")
    private String picture;

    @Schema(description = "空间-角色绑定；传 null 不修改，传空数组清空全部绑定")
    private List<@Valid UserSpaceRoleParam> spaceRoles;
}
