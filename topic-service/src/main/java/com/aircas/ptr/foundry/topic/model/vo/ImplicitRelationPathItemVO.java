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
@Schema(description = "关系路径")
public class ImplicitRelationPathItemVO {

    @Schema(description = "隐含关系校验编号")
    private Long checkId;

    @Schema(description = "路径序号，从1开始")
    private Integer index;

    @Schema(description = "关系跳数")
    private Integer hopCount;

    @Schema(description = "节点列表，按起始到终止顺序")
    private List<ImplicitRelationPathNodeVO> nodes;
}
