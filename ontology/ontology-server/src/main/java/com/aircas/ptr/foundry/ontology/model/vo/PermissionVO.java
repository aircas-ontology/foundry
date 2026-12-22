package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "权限定义")
public class PermissionVO {

    @Schema(description = "权限 ID")
    private Long id;

    @Schema(description = "权限编码")
    private String permissionCode;

    @Schema(description = "权限名称")
    private String permissionName;

    @Schema(description = "资源类型")
    private String resourceType;

    @Schema(description = "操作类型")
    private String operation;

    @Schema(description = "互斥分组")
    private String exclusiveGroup;

    @Schema(description = "前置权限编码，逗号分隔")
    private String requiredPermissionCodes;

    @Schema(description = "排序")
    private Integer sortOrder;
}
