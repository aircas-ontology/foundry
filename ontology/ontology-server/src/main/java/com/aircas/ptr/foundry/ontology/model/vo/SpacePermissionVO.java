package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "空间用户权限信息")
public class SpacePermissionVO {

    @Schema(description = "空间 ID")
    private Integer spaceId;

    @Schema(description = "用户 ID")
    private Integer userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户类型")
    private String userType;

    @Schema(description = "角色 ID")
    private Long roleId;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "权限编码列表")
    private List<String> permissions;

    @Schema(description = "授权人用户 ID")
    private Integer grantedBy;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
