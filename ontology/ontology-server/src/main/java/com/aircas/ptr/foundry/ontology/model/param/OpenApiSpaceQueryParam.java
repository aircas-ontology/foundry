package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "OpenAPI 空间查询参数")
public class OpenApiSpaceQueryParam {

    @NotNull
    @Schema(description = "空间 ID", required = true)
    private Integer spaceId;
}
