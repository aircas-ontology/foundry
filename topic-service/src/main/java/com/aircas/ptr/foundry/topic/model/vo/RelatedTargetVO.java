package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "关联目标")
public class RelatedTargetVO {

    @Schema(description = "对象编号", example = "e1854c49d05e42b19fbcf99ce590ffe0")
    private String ontologyUniqueIdentifier;

    @Schema(description = "实例主键", example = "4")
    private Object entityPrimaryKey;

    @Schema(description = "对象名称", example = "GH6-2205")
    private String ontologyName;
}
