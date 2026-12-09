package com.aircas.ptr.foundry.topic.model.vo;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "隐含关系数据分页")
public class ImplicitRelationCheckPageVO {

    @Schema(description = "编号")
    private Long id;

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

    @Schema(description = "对象实例集合")
    @JsonRawValue
    private String instanceList;

    @Schema(description = "关联类型")
    private String relationType;

    @Schema(description = "更新时间")
    private Date updateTime;
}
