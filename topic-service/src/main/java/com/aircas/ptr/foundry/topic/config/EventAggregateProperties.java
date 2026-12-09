package com.aircas.ptr.foundry.topic.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "event-aggregate")
public class EventAggregateProperties {

    /**
     * 事件聚合分析地址
     */
    private String analyzeUrl;
}
