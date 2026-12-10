package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.config.OntologyProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpMethod;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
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
        JsonNode response = invoke("查询实体关联关系", HttpMethod.POST, ontologyProperties.getEntityLinkUrl(), body,
                "查询实体关联关系失败");
        return readList(response, EntityLink.class, "查询实体关联关系失败");
    }

    /**
     * 查询两个实体之间是否已有关联。返回 true 表示已存在，调用方应丢弃这条隐含关系。
     */
    public boolean hasLinkBetween(String ontologyFrom, Object entityPrimaryKeyFrom,
                                  String ontologyTo, Object entityPrimaryKeyTo) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getEntityLinkBetweenUrl()),
                "实体间关联接口未配置", HttpStatus.BAD_REQUEST);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ontologyUniqueIdentifierFrom", ontologyFrom);
        body.put("entityPrimaryKeyFrom", entityPrimaryKeyFrom);
        body.put("ontologyUniqueIdentifierTo", ontologyTo);
        body.put("entityPrimaryKeyTo", entityPrimaryKeyTo);
        JsonNode response = invoke("查询实体间关联", HttpMethod.POST, ontologyProperties.getEntityLinkBetweenUrl(), body,
                "查询实体间关联失败");
        JsonNode data = response.get("data");
        return data != null && data.isArray() && !data.isEmpty();
    }

    /**
     * 查询一个对象直接相连的对象关系。
     */
    public List<OntologyLink> linksByOntology(String ontologyUniqueIdentifier) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getLinkByOntologyUrl()),
                "对象关系接口未配置", HttpStatus.BAD_REQUEST);
        String url = UriComponentsBuilder.fromUriString(ontologyProperties.getLinkByOntologyUrl())
                .queryParam("ontologyUniqueIdentifier", ontologyUniqueIdentifier)
                .queryParam("direction", "ALL")
                .encode()
                .toUriString();
        JsonNode response = invoke("查询对象关系", HttpMethod.GET, url, null, "查询对象关系失败");
        return readList(response, OntologyLink.class, "查询对象关系失败");
    }

    /**
     * 保存校验时，把隐含关系写回两个实体之间。状态启用，未填写的可见窗口保留原值。
     */
    public void updateRelation(String linkUniqIdentifier, Object entityPrimaryKeyFrom, Object entityPrimaryKeyTo) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyProperties.getEntityUpdateRelationUrl()),
                "更新实体关系接口未配置", HttpStatus.BAD_REQUEST);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("linkUniqIdentifier", linkUniqIdentifier);
        body.put("entityPrimaryKeyFrom", entityPrimaryKeyFrom);
        body.put("entityPrimaryKeyTo", entityPrimaryKeyTo);
        body.put("status", "ENABLE");
        body.put("partialUpdate", true);
        invoke("更新实体关系", HttpMethod.PUT, ontologyProperties.getEntityUpdateRelationUrl(), body, "更新实体关系失败");
    }

    private JsonNode invoke(String action, HttpMethod method, String url, Object body, String failure) {
        String token = currentAccessToken();
        for (int attempt = 1; attempt <= 2; attempt++) {
            log.info("{}请求，method={}，url={}，body={}", action, method, url, write(body));
            try {
                String raw = send(method, url, body, token);
                log.info("{}返回，url={}，body={}", action, url, raw);
                return readSuccess(raw, failure);
            } catch (RestClientResponseException ex) {
                log.warn("{}失败，url={}，status={}，body={}", action, url, ex.getStatusCode().value(), ex.getResponseBodyAsString());
                if (ex.getStatusCode().value() != HttpStatus.UNAUTHORIZED.value() || attempt == 2) {
                    throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
                }
                clearAccessToken();
                token = currentAccessToken();
            } catch (RestClientException ex) {
                log.warn("{}失败，url={}", action, url, ex);
                throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
            }
        }
        throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
    }

    private String send(HttpMethod method, String url, Object body, String token) {
        var request = restClient.method(method)
                .uri(url)
                .header(ACCESS_TOKEN, token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.retrieve().body(String.class);
    }

    private JsonNode readSuccess(String raw, String failure) {
        if (StringUtils.isBlank(raw)) {
            throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
        }
        try {
            JsonNode response = objectMapper.readTree(raw);
            int code = response.path("code").asInt(0);
            String message = response.path("message").asText("");
            PreconditionUtils.checkArgument(code == 200,
                    StringUtils.isBlank(message) ? failure : failure + "：" + message,
                    HttpStatus.BAD_REQUEST);
            return response;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
        }
    }

    private <T> List<T> readList(JsonNode response, Class<T> type, String failure) {
        JsonNode data = response.get("data");
        if (data == null || data.isNull()) {
            return List.of();
        }
        try {
            List<T> result = new ArrayList<>();
            for (JsonNode item : data) {
                result.add(objectMapper.treeToValue(item, type));
            }
            return result;
        } catch (Exception ex) {
            throw new BusinessException(failure, HttpStatus.BAD_REQUEST);
        }
    }

    private String write(Object body) {
        if (body == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception ex) {
            return String.valueOf(body);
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
    public static class EntityLink {
        private String ontologyFrom;
        private String ontologyTo;
        private Object entityPrimaryKeyFrom;
        private Object entityPrimaryKeyTo;
        private String displayNameFrom;
        private String displayNameTo;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OntologyLink {
        private String uniqueIdentifier;
        private String name;
        private String apiName;
        private String ontologyUniqueIdentifierFrom;
        private String ontologyUniqueIdentifierTo;
    }
}
