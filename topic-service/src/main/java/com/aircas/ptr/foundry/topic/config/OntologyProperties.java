package com.aircas.ptr.foundry.topic.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ontology")
public class OntologyProperties {

    /**
     * 实体关联关系查询地址
     */
    private String entityLinkUrl;

    /**
     * 两个实体之间的关联关系查询地址
     */
    private String entityLinkBetweenUrl;

    /**
     * 按对象查询对象关系地址
     */
    private String linkByOntologyUrl;

    /**
     * 更新实体关系地址
     */
    private String entityUpdateRelationUrl;

    /**
     * 更新实体属性地址
     */
    private String entityUpdatePropertyUrl;

    /**
     * 空间分类树（分类及分类下对象）查询地址
     */
    private String categoryTreeUrl;

    /**
     * 对象实例数查询地址
     */
    private String metaStatisticUrl;

    /**
     * 登录地址
     */
    private String loginUrl;

    /**
     * 登录账号
     */
    private String username;

    /**
     * 登录密码
     */
    private String password;
}
