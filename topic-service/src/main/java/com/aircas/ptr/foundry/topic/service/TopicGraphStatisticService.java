package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.enums.TopicStatisticTypeEnum;
import com.aircas.ptr.foundry.topic.model.vo.EntityTypeDistributionVO;
import com.aircas.ptr.foundry.topic.model.vo.TopicGraphStatisticVO;

public interface TopicGraphStatisticService {

    TopicGraphStatisticVO statistic(TopicStatisticTypeEnum topicType, Long topicId);

    EntityTypeDistributionVO entityTypeDistribution(TopicStatisticTypeEnum topicType, Long topicId);
}
