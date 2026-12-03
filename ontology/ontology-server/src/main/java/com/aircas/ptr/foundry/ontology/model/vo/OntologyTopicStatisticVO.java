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
@Schema(description = "当前用户可见主题的资源统计（逐主题 + 总体）")
public class OntologyTopicStatisticVO {

    @Schema(name = "topics", description = "逐个主题的统计，主题即 ontology_space 中 type=1 的空间，按主题 id 倒序；无可见主题时为空数组")
    private List<OntologySpaceStatisticVO> topics;

    @Schema(name = "overall", description = "上述主题的合计；合计行的 spaceId/displayName 为空，"
            + "函数数按 api 跨主题去重（同一 api 出现在多个主题只计一次），其余指标为各主题之和")
    private OntologySpaceStatisticVO overall;
}
