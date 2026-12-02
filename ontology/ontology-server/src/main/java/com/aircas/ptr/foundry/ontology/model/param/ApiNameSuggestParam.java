package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.model.enums.ApiNameKindEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "apiName 自动生成请求")
public class ApiNameSuggestParam {

    @NotBlank(message = "displayName is empty")
    @Schema(name = "displayName", description = "中文名称，先填中文再据此生成英文 apiName", example = "最大飞行高度", required = true)
    private String displayName;

    @NotNull(message = "kind is empty")
    @Schema(name = "kind", description = "apiName 所属类型，决定查重作用域", example = "PROPERTY", required = true)
    private ApiNameKindEnum kind;

    @Schema(name = "spaceId", description = "对象空间 ID；kind 为 META/LINK_GROUP/FUNCTION/ACTION 时必传", example = "156")
    private Integer spaceId;

    @Schema(name = "ontologyId", description = "对象 uniqueIdentifier；kind 为 PROPERTY 时必传", example = "8039c5f9-5579-4ee4-ba94-b2f25f785dd6")
    private String ontologyId;
}
