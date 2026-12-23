package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "角色权限展示项（含当前角色点亮状态）")
public class RolePermissionVO {

    @Schema(description = "权限编码")
    private String permissionCode;

    @Schema(description = "权限名称")
    private String permissionName;

    @Schema(description = "资源类型，用于同一列分组")
    private String resourceType;

    @Schema(description = "资源类型中文名")
    private String resourceName;

    @Schema(description = "操作类型：READ / WRITE")
    private String operation;

    @Schema(description = "操作中文名：读 / 写")
    private String operationName;

    @Schema(description = "互斥分组，同组的权限只能选一个")
    private String exclusiveGroup;

    @Schema(description = "前置权限编码，逗号分隔")
    private String requiredPermissionCodes;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "当前角色是否拥有该权限，前端据此点亮")
    private Boolean selected;
}
