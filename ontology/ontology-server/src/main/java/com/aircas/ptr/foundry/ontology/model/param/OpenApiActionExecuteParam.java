package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "OpenAPI 行为执行参数")
public class OpenApiActionExecuteParam {

    @NotNull
    @Schema(description = "空间 ID", required = true)
    private Integer spaceId;

    @NotBlank
    @Schema(description = "对象唯一标识", required = true)
    private String ontologyUniqueIdentifier;

    @NotBlank
    @Schema(description = "行为 api", required = true)
    private String actionApi;

    @Schema(description = "实例主键；仅基础函数行为可用")
    private Object entityPrimaryKey;

    @Schema(description = "分片序号")
    private Integer shardIndex;

    @Schema(description = "分片总数")
    private Integer shardTotal;
}
