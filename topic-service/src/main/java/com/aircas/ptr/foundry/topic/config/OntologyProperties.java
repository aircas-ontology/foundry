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
     * 空间一级分类实例数查询地址
     */
    private String categoryStatisticUrl;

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
