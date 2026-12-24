package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "创建或编辑用户时可选择的角色")
public record UserAssignableRoleVO(String roleCode, String roleName, String roleType) {
}
