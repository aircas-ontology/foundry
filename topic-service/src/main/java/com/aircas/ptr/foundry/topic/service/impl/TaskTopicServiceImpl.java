package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.TaskStatusEnum;
import com.aircas.ptr.foundry.topic.model.param.TaskTopicCreateParam;
import com.aircas.ptr.foundry.topic.model.param.TaskTopicQueryParam;
import com.aircas.ptr.foundry.topic.model.param.TaskTopicUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.EventAgg;
import com.aircas.ptr.foundry.topic.model.po.EventStage;
import com.aircas.ptr.foundry.topic.model.po.TaskTopic;
import com.aircas.ptr.foundry.topic.model.vo.EventAggVO;
import com.aircas.ptr.foundry.topic.model.vo.EventStageVO;
import com.aircas.ptr.foundry.topic.model.vo.RelatedTargetVO;
import com.aircas.ptr.foundry.topic.model.vo.TaskTopicDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.TaskTopicVO;
import com.aircas.ptr.foundry.topic.repository.EventAggMapper;
import com.aircas.ptr.foundry.topic.repository.EventStageMapper;
import com.aircas.ptr.foundry.topic.repository.TaskTopicMapper;
import com.aircas.ptr.foundry.topic.service.TaskTopicService;
import com.aircas.ptr.foundry.topic.service.support.EventAggregateAnalyzeService;
import com.aircas.ptr.foundry.topic.service.support.OntologySpaceStatisticClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import jakarta.annotation.Resource;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TaskTopicServiceImpl extends ServiceImpl<TaskTopicMapper, TaskTopic> implements TaskTopicService {

    private static final ObjectMapper TASK_TYPE_STAT_MAPPER = new ObjectMapper();

    @Resource
    private EventStageMapper eventStageMapper;

    @Resource
    private EventAggMapper eventAggMapper;

    @Resource
    private OntologySpaceStatisticClient ontologySpaceStatisticClient;

    @Resource
    private EventAggregateAnalyzeService eventAggregateAnalyzeService;

    @Transactional
    @Override
    public Long create(TaskTopicCreateParam param) {
        checkTimeRange(param.getStartTime(), param.getEndTime());
        TaskTopic taskTopic = TaskTopic.builder()
                .taskName(param.getTaskName())
                .taskType(param.getTaskType())
                .taskRegion(param.getTaskRegion())
                .regionPoint(param.getRegionPoint())
                .startTime(param.getStartTime())
                .endTime(param.getEndTime())
                .description(param.getDescription())
                .ontologySpace(param.getOntologySpace())
                .status(param.getStatus() == null ? TaskStatusEnum.RUNNING.getCode() : param.getStatus())
                .creator(StringUtils.isBlank(param.getCreator()) ? "admin" : param.getCreator().trim())
                .deleted(DeletedFlagEnum.NOT_DELETED.getCode())
                .build();
        save(taskTopic);
        Long taskCode = taskTopic.getId();
        String creator = taskTopic.getCreator();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventAggregateAnalyzeService.analyze(taskCode, creator);
            }
        });
        return taskCode;
    }

    @Transactional
    @Override
    public void delete(String taskCode) {
        List<Long> taskCodes = Arrays.stream(taskCode.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(this::parseTaskCode)
                .distinct()
                .toList();
        PreconditionUtils.checkArgument(!taskCodes.isEmpty(), "任务编号不能为空", HttpStatus.BAD_REQUEST);
        long exists = count(new LambdaQueryWrapper<TaskTopic>()
                .in(TaskTopic::getId, taskCodes)
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkArgument(exists == taskCodes.size(), "任务不存在", HttpStatus.BAD_REQUEST);
        update(new LambdaUpdateWrapper<TaskTopic>()
                .in(TaskTopic::getId, taskCodes)
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(TaskTopic::getDeleted, DeletedFlagEnum.DELETED.getCode()));
    }

    @Override
    public TaskTopicDetailVO get(String taskCode) {
        return toDetailVO(requireTask(parseTaskCode(taskCode)));
    }

    @Override
    public List<TaskTopicVO> list(TaskTopicQueryParam param) {
        TaskTopicQueryParam query = param == null ? new TaskTopicQueryParam() : param;
        List<TaskTopic> tasks = list(new LambdaQueryWrapper<TaskTopic>()
                .like(StringUtils.isNotBlank(query.getTaskName()), TaskTopic::getTaskName, query.getTaskName())
                .eq(StringUtils.isNotBlank(query.getTaskType()), TaskTopic::getTaskType, query.getTaskType())
                .eq(StringUtils.isNotBlank(query.getTaskRegion()), TaskTopic::getTaskRegion, query.getTaskRegion())
                .ge(query.getStartTime() != null, TaskTopic::getStartTime, query.getStartTime())
                .le(query.getEndTime() != null, TaskTopic::getEndTime, query.getEndTime())
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .orderByDesc(TaskTopic::getStartTime)
                .orderByAsc(TaskTopic::getId));
        Map<Long, Integer> eventCountByTask = countEventAggByTask(tasks);
        Map<Integer, Optional<OntologySpaceStatisticClient.CategoryNode>> treeCache = new HashMap<>();
        Map<String, Optional<Integer>> instanceCountCache = new HashMap<>();
        return tasks.stream()
                .map(task -> toVO(task, computeSpaceStatistic(task, treeCache, instanceCountCache),
                        eventCountByTask.getOrDefault(task.getId(), 0)))
                .toList();
    }

    /**
     * 目标/分类数量取任务关联空间分类树里的全部对象：各层级对象汇合去重后逐个查实例数，
     * 目标数量为实例数合计，分类统计按对象所属分类汇总；任务未配置有效空间id或本体接口不可用时保留库里存的值
     */
    private SpaceStatistic computeSpaceStatistic(TaskTopic task,
                                                 Map<Integer, Optional<OntologySpaceStatisticClient.CategoryNode>> treeCache,
                                                 Map<String, Optional<Integer>> instanceCountCache) {
        List<Integer> spaceIds = parseSpaceIds(task.getOntologySpace());
        if (spaceIds.isEmpty()) {
            return null;
        }
        Map<Integer, String> categoryNames = new LinkedHashMap<>();
        Map<String, Integer> objectCategory = new LinkedHashMap<>();
        for (Integer spaceId : spaceIds) {
            Optional<OntologySpaceStatisticClient.CategoryNode> tree =
                    treeCache.computeIfAbsent(spaceId, this::loadCategoryTree);
            if (tree.isEmpty()) {
                return null;
            }
            // 根节点“全部”是分类树的容器层，不参与统计
            if (tree.get().getChildren() != null) {
                for (OntologySpaceStatisticClient.CategoryNode child : tree.get().getChildren()) {
                    collectCategoryObjects(child, categoryNames, objectCategory);
                }
            }
        }
        int targetCount = 0;
        Map<Integer, Integer> categoryCounts = new HashMap<>();
        for (Map.Entry<String, Integer> entry : objectCategory.entrySet()) {
            Optional<Integer> instanceCount =
                    instanceCountCache.computeIfAbsent(entry.getKey(), this::loadInstanceCount);
            if (instanceCount.isEmpty()) {
                return null;
            }
            targetCount += instanceCount.get();
            categoryCounts.merge(entry.getValue(), instanceCount.get(), Integer::sum);
        }
        List<Map<String, Object>> items = categoryNames.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", entry.getValue());
                    item.put("count", categoryCounts.getOrDefault(entry.getKey(), 0));
                    return item;
                })
                .toList();
        return new SpaceStatistic(targetCount, writeTaskTypeStat(items));
    }

    private Optional<OntologySpaceStatisticClient.CategoryNode> loadCategoryTree(Integer spaceId) {
        try {
            return Optional.of(ontologySpaceStatisticClient.queryCategoryTree(spaceId));
        } catch (RuntimeException ex) {
            log.warn("查询对象空间 {} 的分类树失败，本次列表使用库中统计值", spaceId, ex);
            return Optional.empty();
        }
    }

    private Optional<Integer> loadInstanceCount(String uniqueIdentifier) {
        try {
            return Optional.of(ontologySpaceStatisticClient.queryInstanceCount(uniqueIdentifier));
        } catch (RuntimeException ex) {
            log.warn("查询对象 {} 的实例数失败，本次列表使用库中统计值", uniqueIdentifier, ex);
            return Optional.empty();
        }
    }

    /**
     * 递归收集分类树各层级的上挂对象，对象按唯一标识去重（同一对象在多个空间出现只计一次）
     */
    private void collectCategoryObjects(OntologySpaceStatisticClient.CategoryNode node,
                                        Map<Integer, String> categoryNames,
                                        Map<String, Integer> objectCategory) {
        if (node == null) {
            return;
        }
        if (node.getCategoryId() != null) {
            categoryNames.putIfAbsent(node.getCategoryId(), node.getName());
            if (node.getOntologyMetaInfos() != null) {
                for (OntologySpaceStatisticClient.MetaInfo meta : node.getOntologyMetaInfos()) {
                    if (meta != null && StringUtils.isNotBlank(meta.getUniqueIdentifier())) {
                        objectCategory.putIfAbsent(meta.getUniqueIdentifier(), node.getCategoryId());
                    }
                }
            }
        }
        if (node.getChildren() != null) {
            for (OntologySpaceStatisticClient.CategoryNode child : node.getChildren()) {
                collectCategoryObjects(child, categoryNames, objectCategory);
            }
        }
    }

    private List<Integer> parseSpaceIds(String ontologySpace) {
        if (StringUtils.isBlank(ontologySpace)) {
            return Collections.emptyList();
        }
        return Arrays.stream(ontologySpace.split(","))
                .map(String::trim)
                .filter(spaceId -> spaceId.matches("\\d+"))
                .map(Integer::valueOf)
                .distinct()
                .toList();
    }

    private String writeTaskTypeStat(List<Map<String, Object>> items) {
        try {
            return TASK_TYPE_STAT_MAPPER.writeValueAsString(items);
        } catch (Exception ex) {
            return "[]";
        }
    }

    /**
     * 事件数量取任务下未删除阶段在 event_agg 中的聚合事件条数
     */
    private Map<Long, Integer> countEventAggByTask(List<TaskTopic> tasks) {
        if (tasks.isEmpty()) {
            return Collections.emptyMap();
        }
        List<EventStage> stages = eventStageMapper.selectList(new LambdaQueryWrapper<EventStage>()
                .select(EventStage::getId, EventStage::getStageId, EventStage::getTaskCode)
                .in(EventStage::getTaskCode, tasks.stream().map(TaskTopic::getId).toList())
                .eq(EventStage::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        if (stages.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Long> taskCodeByStage = stages.stream()
                .collect(Collectors.toMap(this::stageRelationId, EventStage::getTaskCode, (left, right) -> left));
        Map<Long, Integer> eventCountByTask = new HashMap<>();
        eventAggMapper.selectList(new LambdaQueryWrapper<EventAgg>()
                        .select(EventAgg::getStageId)
                        .in(EventAgg::getStageId, taskCodeByStage.keySet()))
                .forEach(event -> {
                    Long taskCode = taskCodeByStage.get(event.getStageId());
                    if (taskCode != null) {
                        eventCountByTask.merge(taskCode, 1, Integer::sum);
                    }
                });
        return eventCountByTask;
    }

    private record SpaceStatistic(int targetCount, String taskTypeStat) {
    }

    @Transactional
    @Override
    public void update(TaskTopicUpdateParam param) {
        checkTimeRange(param.getStartTime(), param.getEndTime());
        checkTaskTypeStat(param.getTaskTypeStat());
        TaskTopic taskTopic = requireTask(param.getId());
        taskTopic.setTaskName(param.getTaskName());
        taskTopic.setTaskType(param.getTaskType());
        taskTopic.setTaskRegion(param.getTaskRegion());
        taskTopic.setRegionPoint(param.getRegionPoint());
        taskTopic.setStartTime(param.getStartTime());
        taskTopic.setEndTime(param.getEndTime());
        taskTopic.setDescription(param.getDescription());
        taskTopic.setOntologySpace(param.getOntologySpace());
        taskTopic.setStatus(param.getStatus());
        taskTopic.setTaskTypeStat(param.getTaskTypeStat());
        taskTopic.setTargetCount(param.getTargetCount());
        taskTopic.setEventCount(param.getEventCount());
        updateById(taskTopic);
    }

    private TaskTopic requireTask(Long taskCode) {
        TaskTopic taskTopic = getOne(new LambdaQueryWrapper<TaskTopic>()
                .eq(TaskTopic::getId, taskCode)
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(taskTopic, "任务不存在", HttpStatus.BAD_REQUEST);
        return taskTopic;
    }

    private Long parseTaskCode(String taskCode) {
        PreconditionUtils.checkArgument(taskCode.matches("\\d+"), "任务不存在", HttpStatus.BAD_REQUEST);
        return Long.valueOf(taskCode);
    }

    private void checkTimeRange(Date startTime, Date endTime) {
        PreconditionUtils.checkArgument(!endTime.before(startTime), "任务结束时间不能早于开始时间", HttpStatus.BAD_REQUEST);
    }

    private void checkTaskTypeStat(String taskTypeStat) {
        JsonNode node;
        try {
            node = TASK_TYPE_STAT_MAPPER.readTree(taskTypeStat);
        } catch (Exception ex) {
            node = null;
        }
        PreconditionUtils.checkArgument(node != null && node.isArray(), "任务类型统计格式不正确", HttpStatus.BAD_REQUEST);
        for (JsonNode item : node) {
            boolean valid = item.isObject()
                    && item.hasNonNull("name") && item.get("name").isTextual()
                    && item.has("count") && item.get("count").isIntegralNumber();
            PreconditionUtils.checkArgument(valid, "任务类型统计格式不正确", HttpStatus.BAD_REQUEST);
        }
    }

    private TaskTopicDetailVO toDetailVO(TaskTopic taskTopic) {
        return TaskTopicDetailVO.builder()
                .id(taskTopic.getId())
                .taskName(taskTopic.getTaskName())
                .taskType(taskTopic.getTaskType())
                .taskRegion(taskTopic.getTaskRegion())
                .regionPoint(taskTopic.getRegionPoint())
                .startTime(taskTopic.getStartTime())
                .endTime(taskTopic.getEndTime())
                .description(taskTopic.getDescription())
                .ontologySpace(taskTopic.getOntologySpace())
                .eventStages(listEventStages(taskTopic.getId()))
                .build();
    }

    private List<EventStageVO> listEventStages(Long taskCode) {
        List<EventStage> stages = eventStageMapper.selectList(new LambdaQueryWrapper<EventStage>()
                .eq(EventStage::getTaskCode, taskCode)
                .eq(EventStage::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .orderByAsc(EventStage::getStartTime)
                .orderByAsc(EventStage::getId));
        if (stages.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, List<EventAggVO>> eventsByStage = listEventAggs(stages.stream().map(this::stageRelationId).toList());
        return stages.stream()
                .map(stage -> toEventStageVO(stage, eventsByStage.getOrDefault(stageRelationId(stage), Collections.emptyList())))
                .toList();
    }

    private Map<Long, List<EventAggVO>> listEventAggs(List<Long> stageCodes) {
        return eventAggMapper.selectList(new LambdaQueryWrapper<EventAgg>()
                        .in(EventAgg::getStageId, stageCodes)
                        .orderByAsc(EventAgg::getEventTime)
                        .orderByAsc(EventAgg::getId))
                .stream()
                .collect(Collectors.groupingBy(EventAgg::getStageId, LinkedHashMap::new,
                        Collectors.mapping(this::toEventAggVO, Collectors.toList())));
    }

    private Long stageRelationId(EventStage stage) {
        return stage.getStageId() != null ? stage.getStageId() : stage.getId();
    }

    private EventStageVO toEventStageVO(EventStage stage, List<EventAggVO> events) {
        return EventStageVO.builder()
                .id(stage.getId())
                .stageId(stage.getStageId())
                .taskCode(stage.getTaskCode())
                .stageName(stage.getStageName())
                .startTime(stage.getStartTime())
                .endTime(stage.getEndTime())
                .eventCount(stage.getEventCount())
                .eventCodes(stage.getEventCodes())
                .events(events)
                .build();
    }

    private EventAggVO toEventAggVO(EventAgg event) {
        return EventAggVO.builder()
                .id(event.getId())
                .eventNo(event.getEventNo())
                .eventTitle(event.getEventTitle())
                .eventTime(event.getEventTime())
                .status(event.getStatus())
                .process(event.getProcess())
                .location(event.getLocation())
                .eventLon(event.getEventLon())
                .eventLat(event.getEventLat())
                .sourceType(event.getSourceType())
                .sourcePlatform(event.getSourcePlatform())
                .confidence(event.getConfidence())
                .eventContent(event.getEventContent())
                .ontologyIdentifier(event.getOntologyUniqueIdentifier())
                .instanceId(event.getInstanceId())
                .ontologyDisplayName(event.getOntologyDisplayName())
                .relatedTargets(readRelatedTargets(event.getRelatedTargets()))
                .build();
    }

    private List<RelatedTargetVO> readRelatedTargets(String relatedTargets) {
        if (StringUtils.isBlank(relatedTargets)) {
            return null;
        }
        try {
            return TASK_TYPE_STAT_MAPPER.readValue(relatedTargets, new TypeReference<List<RelatedTargetVO>>() {
            });
        } catch (Exception ex) {
            log.warn("关联目标无法解析，reason={}", ex.getMessage());
            return null;
        }
    }

    private TaskTopicVO toVO(TaskTopic taskTopic, SpaceStatistic spaceStatistic, int eventCount) {
        return TaskTopicVO.builder()
                .id(taskTopic.getId())
                .taskName(taskTopic.getTaskName())
                .taskType(taskTopic.getTaskType())
                .taskRegion(taskTopic.getTaskRegion())
                .regionPoint(taskTopic.getRegionPoint())
                .startTime(taskTopic.getStartTime())
                .endTime(taskTopic.getEndTime())
                .description(taskTopic.getDescription())
                .ontologySpace(taskTopic.getOntologySpace())
                .status(taskTopic.getStatus())
                .creator(taskTopic.getCreator())
                .createTime(taskTopic.getCreateTime())
                .targetCount(spaceStatistic == null ? taskTopic.getTargetCount() : spaceStatistic.targetCount())
                .taskTypeStat(spaceStatistic == null ? taskTopic.getTaskTypeStat() : spaceStatistic.taskTypeStat())
                .eventCount(eventCount)
                .build();
    }
}
