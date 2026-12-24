package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "用户管理信息；空间 owner 仅看到自己管理空间内的角色")
public class AdminUserVO {

    @Schema(description = "用户 ID")
    private Integer id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户类型：SYSTEM_USER / OPENAPI_USER")
    private String userType;

    @Schema(description = "OpenAPI Key，仅创建响应或详情返回，列表不返回")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String openapiKey;

    @Schema(description = "当前用户是否可编辑该用户资料和角色")
    private boolean editable;

    @Schema(description = "当前用户是否可删除该用户")
    private boolean deletable;

    @Schema(description = "头像")
    private String picture;

    @Schema(description = "空间-角色绑定列表")
    private List<UserSpaceRoleVO> spaceRoles;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
