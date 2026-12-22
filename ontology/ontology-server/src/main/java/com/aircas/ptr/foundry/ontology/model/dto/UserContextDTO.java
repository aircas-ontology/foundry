package com.aircas.ptr.foundry.ontology.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "当前登录用户上下文")
public class UserContextDTO {

    @Schema(description = "用户 ID")
    private Integer userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "是否通过 OpenAPI Key 认证")
    private Boolean openApi;

    /**
     * 用户绑定的对象空间id，为空表示不限制空间
     */
    @Schema(description = "绑定的空间 ID")
    private Integer spaceId;
}
