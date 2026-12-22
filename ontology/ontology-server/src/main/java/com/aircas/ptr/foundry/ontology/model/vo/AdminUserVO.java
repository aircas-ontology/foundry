package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "管理员视角用户信息")
public class AdminUserVO {

    @Schema(description = "用户 ID")
    private Integer id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户类型：SYSTEM_USER / OPENAPI_USER")
    private String userType;

    @Schema(description = "OpenAPI Key，仅 OPENAPI_USER 返回，明文展示")
    private String openapiKey;

    @Schema(description = "头像")
    private String picture;

    @Schema(description = "空间-角色绑定列表")
    private List<UserSpaceRoleVO> spaceRoles;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
