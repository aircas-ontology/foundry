package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

/** OpenAPI 对象创建参数，只暴露对外允许的字段。 */
@Data
@Schema(description = "OpenAPI 对象创建参数")
public class OpenApiObjectCreateParam {

    @NotNull
    @Schema(description = "空间 ID", required = true)
    private Integer spaceId;

    @NotBlank
    @Schema(description = "对象显示名称", required = true)
    private String displayName;

    @NotBlank
    @Schema(description = "对象 apiName", required = true)
    private String apiName;

    @Schema(description = "对象描述")
    private String description;

    @Schema(description = "对象图标 URL")
    private String iconUrl;

    @Schema(description = "分组 ID 集合")
    private Set<String> groupIds;

    @Schema(description = "父对象唯一标识")
    private String parentOntologyUniqueIdentifier;

    @Schema(description = "分类 ID")
    private Integer categoryId;
}
