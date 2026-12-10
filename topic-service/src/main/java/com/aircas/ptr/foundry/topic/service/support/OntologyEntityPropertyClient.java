package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.config.OntologyProperties;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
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
 * 调用本体服务更新实体属性。本体接口的属性值字段名是 propertyValue。
 */
@Component
public class OntologyEntityPropertyClient {

    private static final String ACCESS_TOKEN = "access-token";
    private static final String FAILURE = "更新实体属性失败";

    private final OntologyProperties ontologyProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private volatile String accessToken;

    public OntologyEntityPropertyClient(OntologyProperties ontologyProperties, ObjectMapper objectMapper) {
        this.ontologyProperties = ontologyProperties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public void updateProperty(EntityUpdatePropertyParam param) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getEntityUpdatePropertyUrl()),
                "更新实体属性接口未配置", HttpStatus.BAD_REQUEST);
        UpdateResponse response = parse(request(body(param)));
        PreconditionUtils.checkArgument(response != null && Integer.valueOf(200).equals(response.getCode()),
                StringUtils.isBlank(response == null ? null : response.getMessage())
                        ? FAILURE : FAILURE + "：" + response.getMessage(),
                HttpStatus.BAD_REQUEST);
    }

    private Map<String, Object> body(EntityUpdatePropertyParam param) {
        List<Map<String, Object>> props = param.getProps().stream().map(prop -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("propertyApiName", prop.getPropertyApiName().trim());
            item.put("propertyValue", prop.getPropertyValues());
            return item;
        }).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dataPrimaryKey", param.getDataPrimaryKey().trim());
        body.put("entityPrimaryKey", param.getEntityPrimaryKey().trim());
        body.put("storageGroup", param.getStorageGroup().trim());
        body.put("ontologyIdentifier", param.getOntologyIdentifier().trim());
        body.put("props", props);
        return body;
    }

    private String request(Map<String, Object> body) {
        try {
            return put(body, currentAccessToken());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value()) {
                throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
            }
            clearAccessToken();
            try {
                return put(body, currentAccessToken());
            } catch (RestClientException retryEx) {
                throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
            }
        } catch (RestClientException ex) {
            throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
        }
    }

    private String put(Map<String, Object> body, String token) {
        return restClient.put()
                .uri(ontologyProperties.getEntityUpdatePropertyUrl())
                .header(ACCESS_TOKEN, token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
    }

    private UpdateResponse parse(String raw) {
        try {
            return objectMapper.readValue(raw, UpdateResponse.class);
        } catch (Exception ex) {
            throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
        }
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
    private static class UpdateResponse {
        private Integer code;
        private String message;
    }
}
