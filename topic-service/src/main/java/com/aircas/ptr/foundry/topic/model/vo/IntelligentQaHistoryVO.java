package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.common.constant.DateFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
@JsonPropertyOrder({"id", "content", "taskTopicId", "dialogueGroupId", "returnResult", "deleted", "createTime"})
@Schema(description = "智能问答历史")
public class IntelligentQaHistoryVO {

    @Schema(description = "编号")
    private Long id;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "任务主题编号")
    private Long taskTopicId;

    @Schema(description = "对话组编号")
    private Long dialogueGroupId;

    @Schema(description = "返回结果")
    private String returnResult;

    @Schema(description = "是否删除：0未删除，1已删除")
    private Integer deleted;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date createTime;
}
