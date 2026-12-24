package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/** 登录成功后返回给前端的角色/空间权限信息。 */
@Data
@Builder
@Schema(description = "登录权限信息")
public class UserLoginDataVO {

    @Schema(description = "登录用户的头像地址")
    private String picture;

    @Schema(description = "平台角色；平台管理员为 PLATFORM_ADMIN，普通用户为空")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String role;

    @Schema(description = "普通用户在各空间中的角色和权限")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<SpaceLoginPermissionVO> spacePermissions;
}
