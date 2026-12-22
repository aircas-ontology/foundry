package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
@Schema(description = "用户空间角色绑定")
public class UserSpaceRoleVO {

    @Schema(description = "绑定 ID")
    private Long id;

    @Schema(description = "空间 ID，全局角色为空")
    private Integer spaceId;

    @Schema(description = "空间显示名称")
    private String spaceDisplayName;

    @Schema(description = "角色 ID")
    private Long roleId;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "授权人用户 ID")
    private Integer grantedBy;

    @Schema(description = "创建时间")
    private Date createTime;
}
