package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.DictStatusEnum;
import com.aircas.ptr.foundry.topic.model.param.EventTopicOverviewCreateParam;
import com.aircas.ptr.foundry.topic.model.po.Dict;
import com.aircas.ptr.foundry.topic.model.po.EventTopic;
import com.aircas.ptr.foundry.topic.model.po.EventTopicOverview;
import com.aircas.ptr.foundry.topic.model.vo.EventTopicOverviewStatVO;
import com.aircas.ptr.foundry.topic.repository.DictMapper;
import com.aircas.ptr.foundry.topic.repository.EventTopicMapper;
import com.aircas.ptr.foundry.topic.repository.EventTopicOverviewMapper;
import com.aircas.ptr.foundry.topic.service.EventTopicOverviewService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EventTopicOverviewServiceImpl extends ServiceImpl<EventTopicOverviewMapper, EventTopicOverview>
        implements EventTopicOverviewService {

    private static final String EVENT_TOPIC_TYPE = "event_topic_type";

    @Resource
    private EventTopicMapper eventTopicMapper;

    @Resource
    private DictMapper dictMapper;

    @Transactional
    @Override
    public Long create(EventTopicOverviewCreateParam param) {
        EventTopic eventTopic = eventTopicMapper.selectOne(new LambdaQueryWrapper<EventTopic>()
                .eq(EventTopic::getId, param.getEventTopicId())
                .eq(EventTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(eventTopic, "事件主题不存在", HttpStatus.BAD_REQUEST);
        EventTopicOverview overview = EventTopicOverview.builder()
                .eventTopicId(param.getEventTopicId())
                .type(param.getType())
                .name(param.getName())
                .proportion(param.getProportion())
                .quantity(param.getQuantity())
                .creator(StringUtils.isBlank(param.getCreator()) ? "admin" : param.getCreator().trim())
                .build();
        save(overview);
        return overview.getId();
    }

    @Override
    public List<EventTopicOverviewStatVO> listStats() {
        Map<String, Dict> categories = new LinkedHashMap<>();
        for (Dict dict : dictMapper.selectList(new LambdaQueryWrapper<Dict>()
                .eq(Dict::getGroupCode, EVENT_TOPIC_TYPE)
                .eq(Dict::getStatus, DictStatusEnum.NORMAL.getCode())
                .orderByAsc(Dict::getId))) {
            if (StringUtils.isNotBlank(dict.getDictName())) {
                categories.putIfAbsent(dict.getDictName(), dict);
            }
        }
        if (categories.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> quantities = new LinkedHashMap<>();
        categories.keySet().forEach(name -> quantities.put(name, 0));
        for (EventTopic eventTopic : eventTopicMapper.selectList(new LambdaQueryWrapper<EventTopic>()
                .eq(EventTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .in(EventTopic::getCategory, categories.keySet())
                .select(EventTopic::getCategory))) {
            quantities.computeIfPresent(eventTopic.getCategory(), (name, count) -> count + 1);
        }
        int total = quantities.values().stream().mapToInt(Integer::intValue).sum();
        return categories.values().stream().map(dict -> {
            int quantity = quantities.getOrDefault(dict.getDictName(), 0);
            return EventTopicOverviewStatVO.builder()
                    .id(dict.getId())
                    .type(String.valueOf(dict.getId()))
                    .name(dict.getDictName())
                    .quantity(quantity)
                    .proportion(proportion(quantity, total))
                    .build();
        }).toList();
    }

    private BigDecimal proportion(int quantity, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(quantity).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }
}
