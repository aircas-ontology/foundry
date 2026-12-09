package com.aircas.ptr.foundry.topic.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "upload")
public class UploadProperties {

    /**
     * 没有请求上下文时的访问前缀，不含 /upload。正常创建使用本次请求的主机和端口。
     */
    private String publicBaseUrl;
}
