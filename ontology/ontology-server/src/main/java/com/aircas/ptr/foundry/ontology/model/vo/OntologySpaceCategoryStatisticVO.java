package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "空间一级分类实例统计")
public class OntologySpaceCategoryStatisticVO {

    @Schema(description = "对象空间id")
    private Integer spaceId;

    @Schema(description = "目标数量：各一级分类实例数合计")
    private Integer targetCount;

    @Schema(description = "一级分类实例数，按分类id升序")
    private List<OntologyCategoryInstanceStatVO> categories;
}
