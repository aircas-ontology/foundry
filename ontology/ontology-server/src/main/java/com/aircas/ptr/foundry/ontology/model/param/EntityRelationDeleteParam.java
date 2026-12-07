package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "实体关系删除请求")
public class EntityRelationDeleteParam {

    @Schema(name = "linkUniqIdentifier", description = "关系id", example = "edf3451")
    @NotBlank(message = "linkUniqIdentifier is empty")
    private String linkUniqIdentifier;

    @Schema(name = "entityPrimaryKeyFrom", description = "开始实体主键值")
    @NotNull(message = "entityPrimaryKeyFrom is null")
    private Object entityPrimaryKeyFrom;

    @Schema(name = "entityPrimaryKeyTo", description = "结束实体主键值")
    @NotNull(message = "entityPrimaryKeyTo is null")
    private Object entityPrimaryKeyTo;
}
