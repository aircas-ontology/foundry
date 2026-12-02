package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.config.OntologyProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 调用本体服务查询空间一级分类实例数
 */
@Component
public class OntologySpaceStatisticClient {

    private static final String ACCESS_TOKEN = "access-token";

    private final OntologyProperties ontologyProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private volatile String accessToken;

    public OntologySpaceStatisticClient(OntologyProperties ontologyProperties, ObjectMapper objectMapper) {
        this.ontologyProperties = ontologyProperties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public SpaceCategoryStatistic query(Integer spaceId) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getCategoryStatisticUrl()),
                "空间分类统计接口未配置", HttpStatus.BAD_REQUEST);
        String raw = requestStatistic(spaceId);
        CategoryStatisticResponse response;
        try {
            response = objectMapper.readValue(raw, CategoryStatisticResponse.class);
        } catch (Exception ex) {
            throw new BusinessException("查询空间分类统计失败", HttpStatus.BAD_REQUEST);
        }
        PreconditionUtils.checkArgument(response != null && Integer.valueOf(200).equals(response.getCode()),
                StringUtils.isBlank(response == null ? null : response.getMessage())
                        ? "查询空间分类统计失败" : "查询空间分类统计失败：" + response.getMessage(),
                HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkNotNull(response.getData(), "空间分类统计返回为空", HttpStatus.BAD_REQUEST);
        return response.getData();
    }

    private String requestStatistic(Integer spaceId) {
        try {
            return getStatistic(spaceId, currentAccessToken());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value()) {
                throw new BusinessException(failureMessage(ex), HttpStatus.BAD_REQUEST);
            }
            clearAccessToken();
            try {
                return getStatistic(spaceId, currentAccessToken());
            } catch (RestClientException retryEx) {
                throw new BusinessException(failureMessage(retryEx), HttpStatus.BAD_REQUEST);
            }
        } catch (RestClientException ex) {
            throw new BusinessException(failureMessage(ex), HttpStatus.BAD_REQUEST);
        }
    }

    private String failureMessage(RestClientException ex) {
        if (ex instanceof RestClientResponseException responseException) {
            return "查询空间分类统计失败：HTTP " + responseException.getStatusCode().value()
                    + " " + StringUtils.abbreviate(responseException.getResponseBodyAsString(), 200);
        }
        return "查询空间分类统计失败：" + StringUtils.abbreviate(ex.getMessage(), 200);
    }

    private String getStatistic(Integer spaceId, String token) {
        return restClient.get()
                .uri(ontologyProperties.getCategoryStatisticUrl() + "?spaceId=" + spaceId)
                .header(ACCESS_TOKEN, token)
                .retrieve()
                .body(String.class);
    }

    private String currentAccessToken() {
        String token = accessToken;
        if (StringUtils.isNotBlank(token)) {
            return token;
        }
        synchronized (this) {
            if (StringUtils.isNotBlank(accessToken)) {
                return accessToken;
            }
            accessToken = login();
            return accessToken;
        }
    }

    private void clearAccessToken() {
        synchronized (this) {
            accessToken = null;
        }
    }

    private String login() {
        PreconditionUtils.checkArgument(StringUtils.isNoneBlank(
                        ontologyProperties.getLoginUrl(),
                        ontologyProperties.getUsername(),
                        ontologyProperties.getPassword()),
                "本体登录信息未配置", HttpStatus.BAD_REQUEST);
        Map<String, String> body = new LinkedHashMap<>();
        body.put("username", ontologyProperties.getUsername());
        body.put("password", ontologyProperties.getPassword());
        ResponseEntity<String> response;
        try {
            response = restClient.post()
                    .uri(ontologyProperties.getLoginUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toEntity(String.class);
        } catch (RestClientException ex) {
            throw new BusinessException("本体登录失败", HttpStatus.BAD_REQUEST);
        }
        String token = response.getHeaders().getFirst(ACCESS_TOKEN);
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(token), "本体登录未返回access-token", HttpStatus.BAD_REQUEST);
        return token;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CategoryStatisticResponse {
        private Integer code;
        private String message;
        private SpaceCategoryStatistic data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SpaceCategoryStatistic {
        private Integer spaceId;
        private Integer targetCount;
        private List<SpaceCategoryStat> categories;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SpaceCategoryStat {
        private Integer categoryId;
        private String name;
        private Integer instanceCount;
    }
}
