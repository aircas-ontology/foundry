package com.aircas.ptr.foundry.ontology.model.vo;

import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;

import static com.aircas.ptr.foundry.common.constant.DateFormat.DATE_FORMAT_DEFAULT;

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "按行为查询执行日志VO")
public class ActionExecuteLogVO {

    @Schema(name = "id", description = "日志id")
    private Long id;

    @Schema(name = "actionHandleType", description = "执行来源：MANUAL 手动执行 / TASK 定时调度 / RULE 规则调度")
    private ActionSchedulingTypeEnum actionHandleType;

    @Schema(name = "actionHandleId", description = "记录归属id：MANUAL 为行为id，TASK/RULE 为调度id")
    private Long actionHandleId;

    @Schema(name = "schedulingName", description = "调度名称，手动执行时为空")
    private String schedulingName;

    @Schema(name = "taskStatus", description = "执行状态")
    private TaskStatusEnum taskStatus;

    @Schema(name = "msg", description = "日志消息")
    private String msg;

    @Schema(name = "executeResult", description = "执行结果")
    private String executeResult;

    @Schema(name = "requestParam", description = "请求参数")
    private String requestParam;

    @Schema(name = "triggerTime", description = "触发时间")
    @JsonFormat(pattern = DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date triggerTime;

    @Schema(name = "executeStartTime", description = "开始执行时间")
    @JsonFormat(pattern = DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date executeStartTime;

    @Schema(name = "completeTime", description = "完成时间")
    @JsonFormat(pattern = DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date completeTime;

    @Schema(name = "executorIp", description = "执行机IP")
    private String executorIp;

    @Schema(name = "executorHost", description = "执行机主机名")
    private String executorHost;
}
