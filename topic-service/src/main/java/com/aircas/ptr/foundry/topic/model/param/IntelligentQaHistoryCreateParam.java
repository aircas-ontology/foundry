package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "创建智能问答历史")
public class IntelligentQaHistoryCreateParam {

    @Schema(description = "内容", example = "现在到哪一步了")
    @NotBlank(message = "内容不能为空")
    private String content;

    @Schema(description = "任务主题编号", example = "7")
    @NotNull(message = "任务主题编号不能为空")
    private Long taskTopicId;

    @Schema(description = "对话组编号", example = "3")
    @NotNull(message = "对话组编号不能为空")
    private Long dialogueGroupId;

    @Schema(description = "返回结果，可不传", example = "当前处于发现阶段")
    private String returnResult;
}
