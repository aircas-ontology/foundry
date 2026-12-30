package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.document.EntityRelation;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.vo.SpacePushTopicBackfillVO;

import java.util.List;
import java.util.Map;

/** 将内部数据变更转换为对外约定的空间级 Kafka 订阅消息。 */
public interface EntityChangePushService {

    void publishProperties(String schema, String table, Map<String, Object> before,
                           Map<String, Object> after, String op, Long timestamp);

    void publishRelation(OntologyLinkGroup link, EntityRelation relation, String op);

    /** 确保空间对应的数据推送 Kafka Topic 存在。 */
    void createSpaceTopic(String spaceApi);

    SpacePushTopicBackfillVO backfillSpaceTopics(List<String> spaceApis);

    /** 删除空间对应的数据推送 Kafka Topic。 */
    void deleteSpaceTopic(String spaceApi);
}
