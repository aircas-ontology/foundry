package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "批量更新对象属性和子存储分组关联")
public class OntologyPropertyBatchUpdateParam {

    @Schema(description = "属性列表；为空时只保存子存储分组关联，此时须在 query 传 ontologyUniqueIdentifier")
    private List<@NotNull @Valid OntologyPropertyUpdateParam> properties;

    @Schema(description = "每个已绑定子表的存储分组须指定关联列，无子表时可省略")
    private List<@NotNull @Valid StorageGroupRelation> storageGroupRelations;

    @Data
    public static class StorageGroupRelation {
        @NotBlank
        private String storageGroup;

        @NotBlank
        private String childColumnName;
    }
}
