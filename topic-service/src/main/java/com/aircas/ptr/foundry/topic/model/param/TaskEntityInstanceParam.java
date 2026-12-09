package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "任务属性分析实例")
public class TaskEntityInstanceParam {

    @Schema(description = "实体主键", example = "3")
    @NotNull(message = "实体主键不能为空")
    private Object entityPrimaryKey;

    @Schema(description = "本体唯一标识", example = "ea512d439cd34c6ebbcde6b692261ab5")
    @NotBlank(message = "本体唯一标识不能为空")
    @Size(max = 255, message = "本体唯一标识最长255个字符")
    private String ontologyUniqueIdentifier;
}
