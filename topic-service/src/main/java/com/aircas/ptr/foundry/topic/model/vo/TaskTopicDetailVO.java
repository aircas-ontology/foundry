package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.common.constant.DateFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "任务主题详情")
public class TaskTopicDetailVO {

    @Schema(description = "任务编号")
    private Long id;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "任务类型")
    private String taskType;

    @Schema(description = "任务区域")
    private String taskRegion;

    @Schema(description = "区域点位")
    private String regionPoint;

    @Schema(description = "任务开始时间", example = "2026-11-24 22:02:00")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date startTime;

    @Schema(description = "任务结束时间", example = "2026-11-24 22:02:00")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date endTime;

    @Schema(description = "任务描述")
    private String description;

    @Schema(description = "关联本体空间，多个用逗号分割")
    private String ontologySpace;

    @Schema(description = "事件阶段列表")
    private List<EventStageVO> eventStages;
}
