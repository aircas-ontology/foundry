package com.aircas.ptr.foundry.topic.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "text-extract")
public class TextExtractProperties {

    /**
     * 文本抽取地址
     */
    private String extractUrl;
}
