package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "关系路径查询结果")
public class ImplicitRelationPathVO {

    @Schema(description = "隐含关系编号")
    private Long implicitRelationId;

    @Schema(description = "对象开始id")
    private String ontologyFrom;

    @Schema(description = "实体开始id")
    private String entityPrimaryKeyFrom;

    @Schema(description = "开始实体名称")
    private String displayNameFrom;

    @Schema(description = "对象结束id")
    private String ontologyTo;

    @Schema(description = "实体结束id")
    private String entityPrimaryKeyTo;

    @Schema(description = "结束实体名称")
    private String displayNameTo;

    @Schema(description = "关联类型")
    private String relationType;

    @Schema(description = "所属空间")
    private String belongSpace;

    @Schema(description = "路径数量")
    private Integer pathCount;

    @Schema(description = "路径列表")
    private List<ImplicitRelationPathItemVO> paths;
}
