package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.config.OntologyProperties;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam.Property;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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

    public void updateProperty(String dataPrimaryKey, String entityPrimaryKey, String storageGroup,
                               String ontologyIdentifier, List<Property> properties) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getEntityUpdatePropertyUrl()),
                "更新实体属性接口未配置", HttpStatus.BAD_REQUEST);
        Map<String, Object> body = body(dataPrimaryKey, entityPrimaryKey, storageGroup, ontologyIdentifier, properties);
        log.info("更新实体属性请求，url={}，body={}", ontologyProperties.getEntityUpdatePropertyUrl(), write(body));
        String raw = request(body);
        log.info("更新实体属性返回，url={}，body={}", ontologyProperties.getEntityUpdatePropertyUrl(), raw);
        UpdateResponse response = parse(raw);
        PreconditionUtils.checkArgument(response != null && Integer.valueOf(200).equals(response.getCode()),
                StringUtils.isBlank(response == null ? null : response.getMessage())
                        ? FAILURE : FAILURE + "：" + response.getMessage(),
                HttpStatus.BAD_REQUEST);
    }

    private Map<String, Object> body(String dataPrimaryKey, String entityPrimaryKey, String storageGroup,
                                     String ontologyIdentifier, List<Property> properties) {
        List<Map<String, Object>> props = properties.stream().map(property -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("propertyApiName", property.getPropertyApiName());
            item.put("propertyValue", property.getPropertyValue());
            return item;
        }).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dataPrimaryKey", dataPrimaryKey);
        body.put("entityPrimaryKey", entityPrimaryKey);
        body.put("storageGroup", storageGroup);
        body.put("ontologyIdentifier", ontologyIdentifier);
        body.put("props", props);
        return body;
    }

    private String request(Map<String, Object> body) {
        try {
            return put(body, currentAccessToken());
        } catch (RestClientResponseException ex) {
            log.warn("更新实体属性失败，url={}，status={}，body={}",
                    ontologyProperties.getEntityUpdatePropertyUrl(), ex.getStatusCode().value(), ex.getResponseBodyAsString());
            if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value()) {
                throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
            }
            clearAccessToken();
            try {
                return put(body, currentAccessToken());
            } catch (RestClientException retryEx) {
                log.warn("更新实体属性失败，url={}", ontologyProperties.getEntityUpdatePropertyUrl(), retryEx);
                throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
            }
        } catch (RestClientException ex) {
            log.warn("更新实体属性失败，url={}", ontologyProperties.getEntityUpdatePropertyUrl(), ex);
            throw new BusinessException(FAILURE, HttpStatus.BAD_REQUEST);
        }
    }

    private String write(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception ex) {
            return String.valueOf(body);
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
        log.info("本体登录请求，url={}，username={}", ontologyProperties.getLoginUrl(), ontologyProperties.getUsername());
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
