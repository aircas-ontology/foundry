package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "角色信息")
public class RoleVO {

    @Schema(description = "角色 ID")
    private Long id;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "角色类型：USER / OPENAPI")
    private String roleType;

    @Schema(description = "是否预置角色")
    private Boolean isBuiltin;

    @Schema(description = "权限编码列表")
    private List<String> permissionCodes;

    @Schema(description = "全部权限展示项（含 selected 点亮状态、分组与依赖信息）")
    private List<RolePermissionVO> permissions;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
