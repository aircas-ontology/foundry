package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.TaskStatusEnum;
import com.aircas.ptr.foundry.topic.model.po.EventAgg;
import com.aircas.ptr.foundry.topic.model.po.EventStage;
import com.aircas.ptr.foundry.topic.model.po.TaskTopic;
import com.aircas.ptr.foundry.topic.repository.EventAggMapper;
import com.aircas.ptr.foundry.topic.repository.EventStageMapper;
import com.aircas.ptr.foundry.topic.repository.TaskTopicMapper;
import com.aircas.ptr.foundry.topic.service.support.EventAggregateClient.Aggregation;
import com.aircas.ptr.foundry.topic.service.support.EventAggregateClient.AnalyzeResponse;
import com.aircas.ptr.foundry.topic.service.support.EventAggregateClient.RelatedTarget;
import com.aircas.ptr.foundry.topic.service.support.EventAggregateClient.Stage;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EventAggregateAnalyzeService {

    private static final int EVENT_CODES_MAX = 1024;
    private static final ZoneId ZONE = ZoneId.of("GMT+8");
    private static final DateTimeFormatter TIME = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart()
            .appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true)
            .optionalEnd()
            .toFormatter();
    private static final Pattern TIME_RANGE = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)-(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)$");

    @Resource
    private EventAggregateClient eventAggregateClient;

    @Resource
    private EventStageMapper eventStageMapper;

    @Resource
    private EventAggMapper eventAggMapper;

    @Resource
    private TaskTopicMapper taskTopicMapper;

    @Resource
    private PlatformTransactionManager transactionManager;

    @Resource
    private DataSource dataSource;

    @Resource
    private ObjectMapper objectMapper;

    @Async
    public void analyze(Long taskCode, String creator) {
        try {
            log.info("调用事件聚合分析，task_code={}", taskCode);
            AnalyzeResponse response = eventAggregateClient.analyze(taskCode);
            if (!hasReturn(response)) {
                log.warn("事件聚合分析无返回值，task_code={}，message={}",
                        taskCode, response == null ? null : response.getMessage());
                updateTaskStatus(taskCode, TaskStatusEnum.RUNNING.getCode());
                return;
            }
            List<Stage> stages = response.getStages() == null ? List.of() : response.getStages();
            List<Aggregation> aggregations = response.getAggregations() == null ? List.of() : response.getAggregations();
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                save(taskCode, creator, stages, aggregations);
                updateTaskStatus(taskCode, TaskStatusEnum.FINISHED.getCode());
            });
            log.info("事件聚合分析完成，task_code={}，阶段{}，事件{}，status={}",
                    taskCode, stages.size(), aggregations.size(), TaskStatusEnum.FINISHED.getCode());
        } catch (RuntimeException ex) {
            log.warn("事件聚合分析失败，task_code={}", taskCode, ex);
            updateTaskStatus(taskCode, TaskStatusEnum.RUNNING.getCode());
        }
    }

    private boolean hasReturn(AnalyzeResponse response) {
        return response != null && Boolean.TRUE.equals(response.getSuccess());
    }

    private void updateTaskStatus(Long taskCode, int status) {
        taskTopicMapper.update(null, new LambdaUpdateWrapper<TaskTopic>()
                .eq(TaskTopic::getId, taskCode)
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(TaskTopic::getStatus, status));
        log.info("更新任务主题状态，task_code={}，status={}", taskCode, status);
    }

    private void save(Long taskCode, String creator, List<Stage> stages, List<Aggregation> aggregations) {
        Map<Long, List<Aggregation>> eventsByStage = aggregations.stream()
                .filter(item -> item.getStageId() != null)
                .collect(Collectors.groupingBy(Aggregation::getStageId, LinkedHashMap::new, Collectors.toList()));
        alignIdSequence("event_stage");
        alignIdSequence("event_agg");
        String stageCreator = StringUtils.defaultIfBlank(creator, "admin");
        for (Stage stage : stages) {
            Date startTime = parseTime(stage.getStartTime());
            Date endTime = parseTime(stage.getEndTime());
            if (StringUtils.isBlank(stage.getStageName()) || startTime == null || endTime == null) {
                log.warn("跳过无效事件阶段，task_code={}，stage_id={}，stage_name={}，start_time={}，end_time={}",
                        taskCode, stage.getId(), stage.getStageName(), stage.getStartTime(), stage.getEndTime());
                continue;
            }
            List<Aggregation> events = stage.getId() == null ? List.of() : eventsByStage.getOrDefault(stage.getId(), List.of());
            EventStage row = EventStage.builder()
                    .stageId(stage.getId())
                    .taskCode(taskCode)
                    .stageName(StringUtils.left(stage.getStageName().trim(), 128))
                    .startTime(startTime)
                    .endTime(endTime)
                    .eventCount(stage.getEventCount() == null ? events.size() : stage.getEventCount())
                    .eventCodes(eventCodes(events))
                    .creator(stageCreator)
                    .deleted(DeletedFlagEnum.NOT_DELETED.getCode())
                    .build();
            eventStageMapper.insert(row);
            for (Aggregation event : events) {
                eventAggMapper.insert(toEventAgg(event, stage.getId()));
            }
        }
    }

    private void alignIdSequence(String table) {
        String sql = """
                SELECT setval(pg_get_serial_sequence('%s', 'id'),
                              COALESCE((SELECT MAX(id) FROM %s), 1),
                              (SELECT MAX(id) FROM %s) IS NOT NULL)
                """.formatted(table, table, table);
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException ex) {
            throw new IllegalStateException("校正" + table + "编号序列失败", ex);
        }
    }

    private EventAgg toEventAgg(Aggregation event, Long stageId) {
        return EventAgg.builder()
                .eventNo(StringUtils.trimToNull(event.getEventNo()))
                .eventTitle(StringUtils.trimToNull(event.getEventTitle()))
                .eventTime(rangeStart(event.getTimeRange()))
                .status(StringUtils.trimToNull(event.getStatus()))
                .process(StringUtils.trimToNull(event.getProcess()))
                .taskName(StringUtils.trimToNull(event.getTaskName()))
                .location(StringUtils.trimToNull(event.getLocation()))
                .sourceType(StringUtils.trimToNull(event.getSourceType()))
                .sourcePlatform(StringUtils.trimToNull(event.getSourcePlatform()))
                .confidence(StringUtils.trimToNull(event.getConfidence()))
                .eventContent(StringUtils.trimToNull(event.getEventContent()))
                .stageId(stageId)
                .ontologyUniqueIdentifier(StringUtils.trimToNull(event.getOntologyUniqueIdentifier()))
                .instanceId(StringUtils.trimToNull(event.getInstanceId()))
                .ontologyDisplayName(StringUtils.trimToNull(event.getOntologyDisplayName()))
                .relatedTargets(relatedTargets(event.getRelatedTargets()))
                .build();
    }

    private String relatedTargets(List<RelatedTarget> targets) {
        if (targets == null || targets.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(targets);
        } catch (Exception ex) {
            log.warn("关联目标无法写入，reason={}", ex.getMessage());
            return null;
        }
    }

    private String eventCodes(List<Aggregation> events) {
        StringBuilder codes = new StringBuilder();
        for (Aggregation event : events) {
            String eventNo = StringUtils.trimToNull(event.getEventNo());
            if (eventNo == null) {
                continue;
            }
            int nextLength = codes.isEmpty() ? eventNo.length() : codes.length() + 1 + eventNo.length();
            if (nextLength > EVENT_CODES_MAX) {
                break;
            }
            if (!codes.isEmpty()) {
                codes.append(',');
            }
            codes.append(eventNo);
        }
        return codes.isEmpty() ? null : codes.toString();
    }

    private Date rangeStart(String timeRange) {
        if (StringUtils.isBlank(timeRange)) {
            return null;
        }
        Matcher matcher = TIME_RANGE.matcher(timeRange.trim());
        if (!matcher.matches()) {
            return parseTime(timeRange);
        }
        return parseTime(matcher.group(1));
    }

    private Date parseTime(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String value = text.trim().replace('T', ' ');
        if (value.endsWith("Z")) {
            value = value.substring(0, value.length() - 1);
        }
        int offset = value.indexOf('+');
        if (offset > 0) {
            value = value.substring(0, offset);
        }
        try {
            LocalDateTime time = LocalDateTime.parse(value.trim(), TIME);
            return Date.from(time.atZone(ZONE).toInstant());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
