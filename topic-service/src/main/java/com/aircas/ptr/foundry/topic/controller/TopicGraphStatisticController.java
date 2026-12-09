package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.enums.TopicStatisticTypeEnum;
import com.aircas.ptr.foundry.topic.model.vo.EntityTypeDistributionVO;
import com.aircas.ptr.foundry.topic.model.vo.TopicGraphStatisticVO;
import com.aircas.ptr.foundry.topic.service.TopicGraphStatisticService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "领域知识图谱统计")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/knowledge-graph")
public class TopicGraphStatisticController {

    private final TopicGraphStatisticService topicGraphStatisticService;

    @GetMapping("/statistic")
    @Operation(summary = "按任务主题或事件主题查询关联空间的图谱分类统计")
    public RestResult<TopicGraphStatisticVO> statistic(
            @RequestParam @NotNull
            @Parameter(description = "TASK_TOPIC 任务主题；EVENT_TOPIC 事件主题") TopicStatisticTypeEnum topicType,
            @RequestParam @NotNull @Parameter(description = "主题编号") Long topicId) {
        return RestResult.ofData(topicGraphStatisticService.statistic(topicType, topicId));
    }

    @GetMapping("/entity-type-distribution")
    @Operation(summary = "按任务主题或事件主题查询实体类型分布")
    public RestResult<EntityTypeDistributionVO> entityTypeDistribution(
            @RequestParam @NotNull
            @Parameter(description = "TASK_TOPIC 任务主题；EVENT_TOPIC 事件主题") TopicStatisticTypeEnum topicType,
            @RequestParam @NotNull @Parameter(description = "主题编号") Long topicId) {
        return RestResult.ofData(topicGraphStatisticService.entityTypeDistribution(topicType, topicId));
    }
}
