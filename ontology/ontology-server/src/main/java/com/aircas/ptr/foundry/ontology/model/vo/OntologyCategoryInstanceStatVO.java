package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "分类实例统计")
public class OntologyCategoryInstanceStatVO {

    @Schema(description = "分类id")
    private Integer categoryId;

    @Schema(description = "分类名称")
    private String name;

    @Schema(description = "实例数量，含所有下级分类")
    private Integer instanceCount;
}
