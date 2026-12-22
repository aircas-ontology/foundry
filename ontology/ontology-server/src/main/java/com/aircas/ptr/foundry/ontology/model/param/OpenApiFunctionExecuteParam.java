package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.model.param.FunctionParameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "OpenAPI 函数执行参数")
public class OpenApiFunctionExecuteParam {

    @NotNull
    @Schema(description = "空间 ID", required = true)
    private Integer spaceId;

    @NotBlank
    @Schema(description = "函数 api", required = true)
    private String functionApi;

    @NotBlank
    @Schema(description = "版本号", required = true)
    private String version;

    @Schema(description = "函数参数列表")
    private List<FunctionParameter> parameters;
}
