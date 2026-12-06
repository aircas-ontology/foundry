package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.topic.config.EventAggregateProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class EventAggregateClient {

    private final EventAggregateProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public EventAggregateClient(EventAggregateProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper.copy();
        this.objectMapper.enable(JsonParser.Feature.ALLOW_TRAILING_COMMA);
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(120));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public AnalyzeResponse analyze(Long taskCode) {
        if (StringUtils.isBlank(properties.getAnalyzeUrl())) {
            throw new BusinessException("事件聚合分析接口未配置", HttpStatus.BAD_REQUEST);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("task_code", taskCode);
        String raw;
        try {
            raw = restClient.post()
                    .uri(properties.getAnalyzeUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new BusinessException("事件聚合分析失败", HttpStatus.BAD_REQUEST);
        }
        log.info("事件聚合分析返回，task_code={}，body={}", taskCode, raw);
        try {
            return objectMapper.readValue(raw, AnalyzeResponse.class);
        } catch (Exception ex) {
            log.warn("事件聚合分析返回无法解析，task_code={}，reason={}", taskCode, ex.getMessage());
            throw new BusinessException("事件聚合分析失败", HttpStatus.BAD_REQUEST);
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AnalyzeResponse {
        private Boolean success;
        private String message;
        @JsonProperty("task_code")
        private Long taskCode;
        private List<Aggregation> aggregations;
        private List<Stage> stages;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Stage {
        private Long id;
        @JsonProperty("task_code")
        private Long taskCode;
        @JsonProperty("stage_name")
        private String stageName;
        @JsonProperty("start_time")
        private String startTime;
        @JsonProperty("end_time")
        private String endTime;
        @JsonProperty("event_count")
        private Integer eventCount;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Aggregation {
        @JsonProperty("event_no")
        private String eventNo;
        @JsonProperty("event_title")
        private String eventTitle;
        @JsonProperty("time_range")
        private String timeRange;
        private String status;
        private String process;
        @JsonProperty("task_name")
        private String taskName;
        private String location;
        @JsonProperty("source_type")
        private String sourceType;
        @JsonProperty("source_platform")
        private String sourcePlatform;
        private String confidence;
        @JsonProperty("event_content")
        private String eventContent;
        @JsonProperty("stage_id")
        private Long stageId;
        @JsonProperty("ontology_unique_identifier")
        private String ontologyUniqueIdentifier;
        @JsonProperty("instance_id")
        private String instanceId;
        @JsonProperty("ontology_display_name")
        private String ontologyDisplayName;
        @JsonProperty("related_targets")
        private List<RelatedTarget> relatedTargets;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RelatedTarget {
        private String ontologyUniqueIdentifier;
        private Object entityPrimaryKey;
        private String ontologyName;
    }
}
