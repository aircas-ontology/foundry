package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "关系路径节点")
public class ImplicitRelationPathNodeVO {

    @Schema(description = "节点位置：START起始节点，MIDDLE中间节点，END终止节点")
    private String nodeRole;

    @Schema(description = "节点名称")
    private String displayName;
}
