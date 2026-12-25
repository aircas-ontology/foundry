package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/** OpenAPI 对象更新参数，使用对外统一的 uniqueIdentifier 定位对象。 */
@Data
@Schema(description = "OpenAPI 对象更新参数")
public class OpenApiObjectUpdateParam {
    @NotBlank
    private String uniqueIdentifier;
    private String icon;
    private String apiName;
    @NotBlank
    private String displayName;
    private String description;
    private List<String> groupIds;
    private Integer categoryId;
}
