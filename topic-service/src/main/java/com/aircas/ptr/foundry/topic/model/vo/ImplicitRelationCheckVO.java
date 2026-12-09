package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "隐含关系校验")
public class ImplicitRelationCheckVO {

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

    @Schema(description = "关系链路，每一层为开始实体名称和结束实体名称拼接，多层逗号分割")
    private String relationChain;

    @Schema(description = "对象实例集合")
    private List<RelationInstanceVO> instanceList;

    @Schema(description = "状态：0待校验，1已保存，2已忽略")
    private Integer status;
}
