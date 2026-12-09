package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.enums.TopicStatisticTypeEnum;
import com.aircas.ptr.foundry.topic.model.po.EventTopic;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.po.TaskTopic;
import com.aircas.ptr.foundry.topic.model.vo.EntityTypeDistributionVO;
import com.aircas.ptr.foundry.topic.model.vo.TopicGraphStatisticVO;
import com.aircas.ptr.foundry.topic.repository.EventTopicMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationCheckMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.repository.TaskTopicMapper;
import com.aircas.ptr.foundry.topic.service.TopicGraphStatisticService;
import com.aircas.ptr.foundry.topic.service.support.OntologySpaceStatisticClient;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TopicGraphStatisticServiceImpl implements TopicGraphStatisticService {

    private final TaskTopicMapper taskTopicMapper;
    private final EventTopicMapper eventTopicMapper;
    private final ImplicitRelationMapper implicitRelationMapper;
    private final ImplicitRelationCheckMapper implicitRelationCheckMapper;
    private final OntologySpaceStatisticClient ontologySpaceStatisticClient;

    @Override
    public TopicGraphStatisticVO statistic(TopicStatisticTypeEnum topicType, Long topicId) {
        PreconditionUtils.checkNotNull(topicType, "主题类型不能为空", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkNotNull(topicId, "主题编号不能为空", HttpStatus.BAD_REQUEST);

        TopicRoot root = findTopic(topicType, topicId);
        TopicGraphStatisticVO result = emptyResult(topicType, topicId, root.name());
        if (StringUtils.isBlank(root.ontologySpace())) {
            return result;
        }

        String spaceText = root.ontologySpace().trim();
        PreconditionUtils.checkArgument(spaceText.matches("\\d+"),
                "主题关联空间编号格式不正确", HttpStatus.BAD_REQUEST);
        Integer spaceId;
        try {
            spaceId = Integer.valueOf(spaceText);
        } catch (NumberFormatException ex) {
            throw new com.aircas.ptr.foundry.common.exception.BusinessException(
                    "主题关联空间编号超出有效范围", HttpStatus.BAD_REQUEST);
        }
        result.setOntologySpaceId(spaceId);

        Map<StatisticCategory, Integer> counts = countInstances(spaceId);
        result.setTaskTopicCount(counts.get(StatisticCategory.TASK_TOPIC));
        result.setEventTopicCount(counts.get(StatisticCategory.EVENT_TOPIC));
        result.setTargetCount(counts.get(StatisticCategory.TARGET));
        result.setEventCount(counts.get(StatisticCategory.EVENT));
        result.setFeatureParameterCount(counts.get(StatisticCategory.FEATURE_PARAMETER));
        result.setEquipmentCount(counts.get(StatisticCategory.EQUIPMENT));
        result.setImplicitRelationCount(countImplicitRelations(spaceText));
        return result;
    }

    @Override
    public EntityTypeDistributionVO entityTypeDistribution(TopicStatisticTypeEnum topicType, Long topicId) {
        PreconditionUtils.checkNotNull(topicType, "主题类型不能为空", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkNotNull(topicId, "主题编号不能为空", HttpStatus.BAD_REQUEST);
        TopicRoot root = findTopic(topicType, topicId);

        Integer spaceId = null;
        Map<StatisticCategory, Integer> counts = emptyCategoryCounts();
        int implicitEntityCount = 0;
        if (StringUtils.isNotBlank(root.ontologySpace())) {
            String spaceText = root.ontologySpace().trim();
            PreconditionUtils.checkArgument(spaceText.matches("\\d+"),
                    "主题关联空间编号格式不正确", HttpStatus.BAD_REQUEST);
            try {
                spaceId = Integer.valueOf(spaceText);
            } catch (NumberFormatException ex) {
                throw new com.aircas.ptr.foundry.common.exception.BusinessException(
                        "主题关联空间编号超出有效范围", HttpStatus.BAD_REQUEST);
            }
            counts = countInstances(spaceId);
            implicitEntityCount = countImplicitEntities(spaceText);
        }

        List<EntityTypeDistributionVO.Item> items = List.of(
                distributionItem("TASK_TOPIC", "任务主题", counts.get(StatisticCategory.TASK_TOPIC)),
                distributionItem("TARGET", "目标", counts.get(StatisticCategory.TARGET)),
                distributionItem("EVENT", "事件", counts.get(StatisticCategory.EVENT)),
                distributionItem("FEATURE_PARAMETER", "特征参数", counts.get(StatisticCategory.FEATURE_PARAMETER)),
                distributionItem("EQUIPMENT", "装备", counts.get(StatisticCategory.EQUIPMENT)),
                distributionItem("IMPLICIT_ENTITY", "隐含实体", implicitEntityCount));
        return EntityTypeDistributionVO.builder()
                .topicType(topicType)
                .topicId(topicId)
                .topicName(root.name())
                .ontologySpaceId(spaceId)
                .total(items.stream().mapToInt(EntityTypeDistributionVO.Item::getCount).sum())
                .items(items)
                .build();
    }

    private TopicRoot findTopic(TopicStatisticTypeEnum topicType, Long topicId) {
        if (topicType == TopicStatisticTypeEnum.TASK_TOPIC) {
            TaskTopic topic = taskTopicMapper.selectOne(new LambdaQueryWrapper<TaskTopic>()
                    .eq(TaskTopic::getId, topicId)
                    .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
            PreconditionUtils.checkNotNull(topic, "任务主题不存在", HttpStatus.BAD_REQUEST);
            return new TopicRoot(topic.getTaskName(), topic.getOntologySpace());
        }
        EventTopic topic = eventTopicMapper.selectOne(new LambdaQueryWrapper<EventTopic>()
                .eq(EventTopic::getId, topicId)
                .eq(EventTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(topic, "事件主题不存在", HttpStatus.BAD_REQUEST);
        return new TopicRoot(topic.getEventName(), topic.getOntologySpace());
    }

    private Map<StatisticCategory, Integer> countInstances(Integer spaceId) {
        Map<StatisticCategory, Set<String>> objects = new EnumMap<>(StatisticCategory.class);
        for (StatisticCategory category : StatisticCategory.values()) {
            objects.put(category, new HashSet<>());
        }
        collectObjects(ontologySpaceStatisticClient.queryCategoryTree(spaceId), null, objects);

        Map<String, Integer> instanceCountCache = new HashMap<>();
        Map<StatisticCategory, Integer> result = new EnumMap<>(StatisticCategory.class);
        for (StatisticCategory category : StatisticCategory.values()) {
            int count = objects.get(category).stream()
                    .mapToInt(identifier -> instanceCountCache.computeIfAbsent(identifier,
                            ontologySpaceStatisticClient::queryInstanceCount))
                    .sum();
            result.put(category, count);
        }
        return result;
    }

    private void collectObjects(OntologySpaceStatisticClient.CategoryNode node,
                                StatisticCategory inheritedCategory,
                                Map<StatisticCategory, Set<String>> objects) {
        if (node == null) {
            return;
        }
        StatisticCategory current = StatisticCategory.fromName(node.getName());
        if (current == null) {
            current = inheritedCategory;
        }
        if (current != null && node.getOntologyMetaInfos() != null) {
            for (OntologySpaceStatisticClient.MetaInfo meta : node.getOntologyMetaInfos()) {
                if (meta != null && StringUtils.isNotBlank(meta.getUniqueIdentifier())) {
                    objects.get(current).add(meta.getUniqueIdentifier());
                }
            }
        }
        if (node.getChildren() != null) {
            for (OntologySpaceStatisticClient.CategoryNode child : node.getChildren()) {
                collectObjects(child, current, objects);
            }
        }
    }

    private int countImplicitRelations(String spaceId) {
        return implicitRelationMapper.selectList(new LambdaQueryWrapper<ImplicitRelation>()
                        .select(ImplicitRelation::getImplicitCount)
                        .eq(ImplicitRelation::getBelongSpace, spaceId))
                .stream()
                .map(ImplicitRelation::getImplicitCount)
                .filter(java.util.Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
    }

    private int countImplicitEntities(String spaceId) {
        List<Long> relationIds = implicitRelationMapper.selectList(new LambdaQueryWrapper<ImplicitRelation>()
                        .select(ImplicitRelation::getId)
                        .eq(ImplicitRelation::getBelongSpace, spaceId))
                .stream()
                .map(ImplicitRelation::getId)
                .filter(Objects::nonNull)
                .toList();
        if (relationIds.isEmpty()) {
            return 0;
        }
        return (int) implicitRelationCheckMapper.selectList(new LambdaQueryWrapper<ImplicitRelationCheck>()
                        .select(ImplicitRelationCheck::getOntologyTo, ImplicitRelationCheck::getEntityPrimaryKeyTo)
                        .in(ImplicitRelationCheck::getImplicitRelationId, relationIds)
                        .ne(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.IGNORED.getCode())
                        .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()))
                .stream()
                .filter(item -> StringUtils.isNotBlank(item.getOntologyTo())
                        && StringUtils.isNotBlank(item.getEntityPrimaryKeyTo()))
                .map(item -> item.getOntologyTo() + "\u0000" + item.getEntityPrimaryKeyTo())
                .distinct()
                .count();
    }

    private Map<StatisticCategory, Integer> emptyCategoryCounts() {
        Map<StatisticCategory, Integer> counts = new EnumMap<>(StatisticCategory.class);
        for (StatisticCategory category : StatisticCategory.values()) {
            counts.put(category, 0);
        }
        return counts;
    }

    private EntityTypeDistributionVO.Item distributionItem(String type, String name, Integer count) {
        return EntityTypeDistributionVO.Item.builder()
                .type(type)
                .name(name)
                .count(count == null ? 0 : count)
                .build();
    }

    private TopicGraphStatisticVO emptyResult(TopicStatisticTypeEnum topicType, Long topicId, String topicName) {
        return TopicGraphStatisticVO.builder()
                .topicType(topicType)
                .topicId(topicId)
                .topicName(topicName)
                .taskTopicCount(0)
                .eventTopicCount(0)
                .targetCount(0)
                .eventCount(0)
                .featureParameterCount(0)
                .equipmentCount(0)
                .implicitRelationCount(0)
                .build();
    }

    private record TopicRoot(String name, String ontologySpace) {
    }

    private enum StatisticCategory {
        TASK_TOPIC("任务主题"),
        EVENT_TOPIC("事件主题"),
        TARGET("目标"),
        EVENT("事件"),
        FEATURE_PARAMETER("特征参数"),
        EQUIPMENT("装备");

        private final String categoryName;

        StatisticCategory(String categoryName) {
            this.categoryName = categoryName;
        }

        private static StatisticCategory fromName(String name) {
            if (StringUtils.isBlank(name)) {
                return null;
            }
            for (StatisticCategory category : values()) {
                if (category.categoryName.equals(name.trim())) {
                    return category;
                }
            }
            return null;
        }
    }
}
