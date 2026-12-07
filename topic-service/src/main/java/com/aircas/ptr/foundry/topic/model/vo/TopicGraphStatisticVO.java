package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.topic.model.enums.TopicStatisticTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "任务主题或事件主题关联空间的图谱分类统计")
public class TopicGraphStatisticVO {

    @Schema(description = "主题类型：TASK_TOPIC 任务主题，EVENT_TOPIC 事件主题")
    private TopicStatisticTypeEnum topicType;

    @Schema(description = "任务主题或事件主题编号")
    private Long topicId;

    @Schema(description = "主题名称")
    private String topicName;

    @Schema(description = "唯一关联空间编号")
    private Integer ontologySpaceId;

    private Integer taskTopicCount;
    private Integer eventTopicCount;
    private Integer targetCount;
    private Integer eventCount;
    private Integer featureParameterCount;
    private Integer equipmentCount;
    private Integer implicitRelationCount;
}
