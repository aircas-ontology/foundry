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

@Component
public class OntologyEntityLinkClient {

    private static final String ACCESS_TOKEN = "access-token";

    private final OntologyProperties ontologyProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private volatile String accessToken;

    public OntologyEntityLinkClient(OntologyProperties ontologyProperties, ObjectMapper objectMapper) {
        this.ontologyProperties = ontologyProperties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public List<EntityLink> query(Object entityPrimaryKey, String ontologyUniqueIdentifier) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getEntityLinkUrl()),
                "实体关联关系接口未配置", HttpStatus.BAD_REQUEST);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("entityPrimaryKey", entityPrimaryKey);
        body.put("ontologyUniqueIdentifier", ontologyUniqueIdentifier);
        String raw = requestLinks(body);
        LinkResponse response;
        try {
            response = objectMapper.readValue(raw, LinkResponse.class);
        } catch (Exception ex) {
            throw new BusinessException("查询实体关联关系失败", HttpStatus.BAD_REQUEST);
        }
        PreconditionUtils.checkArgument(response != null && Integer.valueOf(200).equals(response.getCode()),
                StringUtils.isBlank(response == null ? null : response.getMessage())
                        ? "查询实体关联关系失败" : "查询实体关联关系失败：" + response.getMessage(),
                HttpStatus.BAD_REQUEST);
        return response.getData() == null ? List.of() : response.getData();
    }

    private String requestLinks(Map<String, Object> body) {
        try {
            return postLinks(body, currentAccessToken());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value()) {
                throw new BusinessException("查询实体关联关系失败", HttpStatus.BAD_REQUEST);
            }
            clearAccessToken();
            try {
                return postLinks(body, currentAccessToken());
            } catch (RestClientException retryEx) {
                throw new BusinessException("查询实体关联关系失败", HttpStatus.BAD_REQUEST);
            }
        } catch (RestClientException ex) {
            throw new BusinessException("查询实体关联关系失败", HttpStatus.BAD_REQUEST);
        }
    }

    private String postLinks(Map<String, Object> body, String token) {
        return restClient.post()
                .uri(ontologyProperties.getEntityLinkUrl())
                .header(ACCESS_TOKEN, token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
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
    public static class LinkResponse {
        private Integer code;
        private String message;
        private List<EntityLink> data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EntityLink {
        private String ontologyFrom;
        private String ontologyTo;
        private Object entityPrimaryKeyFrom;
        private Object entityPrimaryKeyTo;
        private String displayNameFrom;
        private String displayNameTo;
    }
}
