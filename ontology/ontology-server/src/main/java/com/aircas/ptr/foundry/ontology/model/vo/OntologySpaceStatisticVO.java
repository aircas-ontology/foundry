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
@Schema(description = "对象空间资源统计")
public class OntologySpaceStatisticVO {

    @Schema(name = "spaceId", description = "对象空间id（主题统计中为主题id）")
    private Integer spaceId;

    @Schema(name = "displayName", description = "空间/主题名称")
    private String displayName;

    @Schema(name = "ontologyCount", description = "对象数量")
    private Integer ontologyCount;

    @Schema(name = "linkCount", description = "关系数量")
    private Integer linkCount;

    @Schema(name = "functionCount", description = "函数算子数量")
    private Integer functionCount;

    @Schema(name = "actionCount", description = "行为数量")
    private Integer actionCount;

    @Schema(name = "actionSchedulingCount", description = "行为调度数量（规则+任务）")
    private Integer actionSchedulingCount;

    @Schema(name = "entityCount", description = "实例数量（空间内对象主表在数据湖中的行数合计，一张表被多个对象共用只计一次）")
    private Integer entityCount;

    @Schema(name = "datasourceSizeBytes", description = "数据存储量（数据湖中本空间 schema 占用的磁盘字节数，含索引与 TOAST）")
    private Long datasourceSizeBytes;
}
