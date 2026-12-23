package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/** 用户在单个空间中的角色和权限。 */
@Data
@Builder
@Schema(description = "空间角色权限")
public class SpaceLoginPermissionVO {

    @Schema(description = "空间 ID")
    private Integer spaceId;

    @Schema(description = "角色编码")
    private String role;

    @Schema(description = "权限编码；SPACE_ADMIN 不展开权限，不返回该字段")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<String> permissions;
}
