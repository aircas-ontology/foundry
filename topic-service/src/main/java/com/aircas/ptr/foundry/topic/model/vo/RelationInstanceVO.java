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
@Schema(description = "对象实例")
public class RelationInstanceVO {

    @Schema(description = "实例对象编号")
    private String entityPrimaryKey;

    @Schema(description = "对象编号")
    private String ontologyUniqueIdentifier;
}
