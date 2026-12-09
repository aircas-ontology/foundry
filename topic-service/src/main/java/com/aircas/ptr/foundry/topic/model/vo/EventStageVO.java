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
@Schema(description = "事件阶段")
public class EventStageVO {

    @Schema(description = "事件阶段编号")
    private Long id;

    @Schema(description = "第三方阶段编号，关联聚合事件")
    private Long stageId;

    @Schema(description = "任务编号")
    private Long taskCode;

    @Schema(description = "事件阶段名称")
    private String stageName;

    @Schema(description = "事件阶段开始时间", example = "2026-11-24 22:02:00")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date startTime;

    @Schema(description = "事件阶段结束时间", example = "2026-11-24 22:02:00")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date endTime;

    @Schema(description = "事件数量")
    private Integer eventCount;

    @Schema(description = "事件编号，多个用逗号分割")
    private String eventCodes;

    @Schema(description = "阶段下的聚合事件列表")
    private List<EventAggVO> events;
}
