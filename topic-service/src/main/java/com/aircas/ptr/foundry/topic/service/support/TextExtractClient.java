package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.topic.config.TextExtractProperties;
import com.aircas.ptr.foundry.topic.model.param.UploadFileExtractParam;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TextExtractClient {

    private final TextExtractProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public TextExtractClient(TextExtractProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(120));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public List<ExtractGroup> extract(Long fileId, String text, List<UploadFileExtractParam.Instance> instances) {
        if (StringUtils.isBlank(properties.getExtractUrl())) {
            throw new BusinessException("文本抽取接口未配置", HttpStatus.BAD_REQUEST);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fileId", fileId);
        body.put("text", text);
        List<Map<String, Object>> instanceBody = new ArrayList<>();
        for (UploadFileExtractParam.Instance instance : instances) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("entityPrimaryKey", instance.getEntityPrimaryKey());
            item.put("ontologyUniqueIdentifier", instance.getOntologyUniqueIdentifier());
            instanceBody.add(item);
        }
        body.put("instances", instanceBody);
        String raw;
        try {
            raw = restClient.post()
                    .uri(properties.getExtractUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new BusinessException("文本抽取失败", HttpStatus.BAD_REQUEST);
        }
        if (StringUtils.isBlank(raw)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<List<ExtractGroup>>() {
            });
        } catch (Exception ex) {
            throw new BusinessException("文本抽取失败", HttpStatus.BAD_REQUEST);
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExtractGroup {
        private Object entityPrimaryKey;
        private String ontologyUniqueIdentifier;
        private List<ExtractProperty> list;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExtractProperty {
        private Object entityPrimaryKey;
        private String propertyApiName;
        private String propertyDisplayName;
        private String propertyUniqIdentifier;
        private Object propertyValues;
    }
}
