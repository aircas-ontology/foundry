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
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 调用本体服务查询空间分类树（分类及分类下对象）与对象实例数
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

    /**
     * 查询空间整个分类树，每个节点带该分类下的对象
     */
    public CategoryNode queryCategoryTree(Integer spaceId) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getCategoryTreeUrl()),
                "空间分类树接口未配置", HttpStatus.BAD_REQUEST);
        String url = UriComponentsBuilder.fromUriString(ontologyProperties.getCategoryTreeUrl())
                .queryParam("spaceId", spaceId)
                .encode()
                .toUriString();
        CategoryTreeResponse response = parse(request(url, "查询空间分类树失败"), CategoryTreeResponse.class, "查询空间分类树失败");
        checkSuccess(response.getCode(), response.getMessage(), "查询空间分类树失败");
        PreconditionUtils.checkNotNull(response.getData(), "空间分类树返回为空", HttpStatus.BAD_REQUEST);
        return response.getData();
    }

    /**
     * 查询单个对象的主表实例数
     */
    public Integer queryInstanceCount(String uniqueIdentifier) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getMetaStatisticUrl()),
                "对象实例统计接口未配置", HttpStatus.BAD_REQUEST);
        String url = UriComponentsBuilder.fromUriString(ontologyProperties.getMetaStatisticUrl())
                .queryParam("uniqueIdentifier", uniqueIdentifier)
                .encode()
                .toUriString();
        MetaStatisticResponse response = parse(request(url, "查询对象实例统计失败"), MetaStatisticResponse.class, "查询对象实例统计失败");
        checkSuccess(response.getCode(), response.getMessage(), "查询对象实例统计失败");
        PreconditionUtils.checkNotNull(response.getData(), "对象实例统计返回为空", HttpStatus.BAD_REQUEST);
        return response.getData().getEntityCount() == null ? 0 : response.getData().getEntityCount();
    }

    private void checkSuccess(Integer code, String message, String failurePrefix) {
        PreconditionUtils.checkArgument(Integer.valueOf(200).equals(code),
                StringUtils.isBlank(message) ? failurePrefix : failurePrefix + "：" + message,
                HttpStatus.BAD_REQUEST);
    }

    private <T> T parse(String raw, Class<T> type, String failurePrefix) {
        try {
            T response = objectMapper.readValue(raw, type);
            PreconditionUtils.checkNotNull(response, failurePrefix, HttpStatus.BAD_REQUEST);
            return response;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(failurePrefix, HttpStatus.BAD_REQUEST);
        }
    }

    private String request(String url, String failurePrefix) {
        try {
            return get(url, currentAccessToken());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value()) {
                throw new BusinessException(failureMessage(failurePrefix, ex), HttpStatus.BAD_REQUEST);
            }
            clearAccessToken();
            try {
                return get(url, currentAccessToken());
            } catch (RestClientException retryEx) {
                throw new BusinessException(failureMessage(failurePrefix, retryEx), HttpStatus.BAD_REQUEST);
            }
        } catch (RestClientException ex) {
            throw new BusinessException(failureMessage(failurePrefix, ex), HttpStatus.BAD_REQUEST);
        }
    }

    private String failureMessage(String failurePrefix, RestClientException ex) {
        if (ex instanceof RestClientResponseException responseException) {
            return failurePrefix + "：HTTP " + responseException.getStatusCode().value()
                    + " " + StringUtils.abbreviate(responseException.getResponseBodyAsString(), 200);
        }
        return failurePrefix + "：" + StringUtils.abbreviate(ex.getMessage(), 200);
    }

    private String get(String url, String token) {
        return restClient.get()
                .uri(url)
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
    public static class CategoryTreeResponse {
        private Integer code;
        private String message;
        private CategoryNode data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CategoryNode {
        private Integer categoryId;
        private String name;
        private List<MetaInfo> ontologyMetaInfos;
        private List<CategoryNode> children;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaInfo {
        private String uniqueIdentifier;
        private String displayName;
        private Integer ontologyCategoryId;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaStatisticResponse {
        private Integer code;
        private String message;
        private MetaStatistic data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaStatistic {
        private String uniqueIdentifier;
        private Integer entityCount;
    }
}
