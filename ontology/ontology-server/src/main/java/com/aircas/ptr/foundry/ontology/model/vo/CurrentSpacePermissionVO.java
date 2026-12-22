package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "当前用户在空间中的生效权限")
public class CurrentSpacePermissionVO {

    @Schema(description = "空间 ID")
    private Integer spaceId;

    @Schema(description = "用户 ID")
    private Integer userId;

    @Schema(description = "角色 ID")
    private Long roleId;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "权限编码列表")
    private List<String> permissions;

    @Schema(description = "空间权限")
    private PermissionFlags space;

    @Schema(description = "对象权限")
    private PermissionFlags object;

    @Schema(description = "关系权限")
    private PermissionFlags relation;

    @Schema(description = "函数权限")
    private PermissionFlags function;

    @Schema(description = "行为权限")
    private PermissionFlags action;

    @Schema(description = "调度权限")
    private PermissionFlags schedule;

    @Data
    @Builder
    @Schema(description = "读/写权限标记")
    public static class PermissionFlags {

        @Schema(description = "是否可读")
        private boolean read;

        @Schema(description = "是否可写")
        private boolean write;
    }
}
