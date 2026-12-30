package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.filter.LoggingFilter;
import com.aircas.ptr.foundry.common.util.IdGenerator;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.context.OntologyLogContext;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLog;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Array;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OntologyLogService {

    private static final int PARAMS_LIMIT = 16 * 1024;
    private static final int MESSAGE_LIMIT = 500;

    private final ElasticsearchOperations elasticsearchOperations;
    private final ObjectMapper objectMapper;
    private final AuthorizationService authorizationService;
    private final OntologySpaceMapper ontologySpaceMapper;
    private final SysRoleMapper sysRoleMapper;

    public IPage<OntologyLog> page(String sourceType, String resourceType, String operationName,
                                   Integer userId, String username, Integer spaceId, String status,
                                   Date startTime, Date endTime,
                                   Integer pageNum, Integer pageSize) {
        authorizationService.requireAdmin();
        int current = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);

        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> {
                    if (StringUtils.hasText(sourceType)) {
                        bool.filter(f -> f.term(t -> t.field("source_type").value(trim(sourceType))));
                    }
                    if (StringUtils.hasText(resourceType)) {
                        bool.filter(f -> f.term(t -> t.field("resource_type").value(trim(resourceType))));
                    }
                    if (StringUtils.hasText(operationName)) {
                        bool.filter(f -> f.wildcard(w -> w.field("operation_name")
                                .value("*" + trim(operationName) + "*")));
                    }
                    if (userId != null) {
                        bool.filter(f -> f.term(t -> t.field("user_id").value(userId.longValue())));
                    }
                    if (StringUtils.hasText(username)) {
                        bool.filter(f -> f.wildcard(w -> w.field("username")
                                .value("*" + trim(username) + "*")));
                    }
                    if (spaceId != null) {
                        bool.filter(f -> f.term(t -> t.field("space_id").value(spaceId.longValue())));
                    }
                    if (StringUtils.hasText(status)) {
                        String normalizedStatus = trim(status).toUpperCase(Locale.ROOT);
                        bool.filter(f -> f.match(m -> m.field("status").query(normalizedStatus)));
                    }
                    if (startTime != null || endTime != null) {
                        bool.filter(f -> f.range(r -> r.date(d -> {
                            d.field("create_time");
                            if (startTime != null) {
                                d.gte(startTime.toInstant().toString());
                            }
                            if (endTime != null) {
                                d.lt(endTime.toInstant().toString());
                            }
                            return d;
                        })));
                    }
                    return bool;
                }))
                .withPageable(PageRequest.of(current - 1, size))
                .withSort(Sort.by(Sort.Order.desc("create_time"), Sort.Order.desc("_id")))
                .build();

        var hits = elasticsearchOperations.search(query, OntologyLog.class);
        Page<OntologyLog> result = new Page<>(current, size, hits.getTotalHits());
        var records = hits.getSearchHits().stream().map(SearchHit::getContent).toList();
        enrichDisplayFields(records);
        result.setRecords(records);
        return result;
    }

    public OntologyLog detail(String id) {
        authorizationService.requireAdmin();
        OntologyLog record = elasticsearchOperations.get(id, OntologyLog.class);
        PreconditionUtils.checkNotNull(record, "操作日志不存在", HttpStatus.NOT_FOUND);
        enrichDisplayFields(List.of(record));
        return record;
    }

    private void enrichDisplayFields(List<OntologyLog> records) {
        enrichSpaceNames(records);
        enrichOperatorRoleNames(records);
    }

    private void enrichSpaceNames(List<OntologyLog> records) {
        Set<Integer> spaceIds = records.stream()
                .map(OntologyLog::getSpaceId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (spaceIds.isEmpty()) {
            return;
        }
        Map<Integer, String> spaceNames = ontologySpaceMapper.selectBatchIds(spaceIds).stream()
                .collect(Collectors.toMap(OntologySpace::getId, OntologySpace::getDisplayName,
                        (first, ignored) -> first, java.util.LinkedHashMap::new));
        records.forEach(record -> record.setSpaceName(spaceNames.get(record.getSpaceId())));
    }

    private void enrichOperatorRoleNames(List<OntologyLog> records) {
        Set<String> roleCodes = records.stream()
                .map(OntologyLog::getOperatorRole)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        if (roleCodes.isEmpty()) {
            return;
        }
        Map<String, String> roleNames = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .in(SysRole::getRoleCode, roleCodes))
                .stream()
                .filter(role -> StringUtils.hasText(role.getRoleCode()) && StringUtils.hasText(role.getRoleName()))
                .collect(Collectors.toMap(SysRole::getRoleCode, SysRole::getRoleName,
                        (first, ignored) -> first, java.util.LinkedHashMap::new));
        records.forEach(record -> {
            String roleCode = record.getOperatorRole();
            if (StringUtils.hasText(roleCode)) {
                record.setOperatorRole(roleNames.getOrDefault(roleCode, defaultRoleName(roleCode)));
            }
        });
    }

    private String defaultRoleName(String roleCode) {
        return switch (roleCode) {
            case "PLATFORM_ADMIN" -> "平台管理员";
            case "SPACE_ADMIN" -> "空间管理员";
            case "SPACE_VIEWER" -> "空间读角色";
            case "SPACE_EDITOR" -> "空间写角色";
            case "NO_PERMISSION" -> "无";
            case "SPACE_ALL_READ" -> "OpenAPI 空间读角色";
            case "SPACE_ALL_WRITE" -> "OpenAPI 空间写角色";
            case "OPENAPI_USER" -> "OpenAPI 用户";
            default -> roleCode;
        };
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    public void record(JoinPoint joinPoint, OntologyLogContext.Marker marker,
                       Throwable failure, long durationMs) {
        HttpServletRequest request = currentRequest();
        UserContextDTO user = com.aircas.ptr.foundry.ontology.context.UserContextHolder.get();
        if (request == null || user == null || user.getUserId() == null) {
            return;
        }

        String sourceType = sourceType(request, user);
        String operationName = operationName(joinPoint);
        String status = status(failure);
        String message = failure == null ? null : limit(failure.getMessage(), MESSAGE_LIMIT);
        String requestParams = serializeArguments(joinPoint);
        String role = operatorRole(user, marker == null ? null : marker.spaceId());

        String requestId = request.getHeader(LoggingFilter.LOG_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = MDC.get(LoggingFilter.LOG_ID_KEY);
        }
        if (requestId == null || requestId.isBlank()) {
            requestId = IdGenerator.generateLogId();
        }

        OntologyLog record = OntologyLog.builder()
                .id(IdGenerator.generateUUID())
                .sourceType(sourceType)
                .resourceType(marker != null && marker.resourceType() != null
                        ? marker.resourceType().name() : null)
                .operationName(operationName)
                .userId(user.getUserId())
                .username(user.getUsername())
                .operatorRole(role)
                .spaceId(marker == null ? null : marker.spaceId())
                .requestId(requestId)
                .requestUri(request.getRequestURI())
                .requestParams(requestParams)
                .status(status)
                .message(message)
                .durationMs(durationMs)
                .clientIp(clientIp(request))
                .createTime(new Date())
                .build();
        try {
            elasticsearchOperations.save(record);
        } catch (Exception e) {
            // 审计日志不能影响原业务请求，只记录失败原因。
            log.warn("写入 Elasticsearch 操作日志失败，operation={}, source={}", operationName, sourceType, e);
        }
    }

    private String operatorRole(UserContextDTO user, Integer spaceId) {
        try {
            if (Boolean.TRUE.equals(user.getOpenApi())) {
                return "OPENAPI_USER";
            }
            return authorizationService.currentOperatorRole(spaceId);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String sourceType(HttpServletRequest request, UserContextDTO user) {
        if (Boolean.TRUE.equals(user.getOpenApi())) {
            return "OPENAPI";
        }
        String uri = request.getRequestURI();
        if (uri != null && (uri.contains("/mcp") || uri.endsWith("/sse"))) {
            return "MCP";
        }
        return "WEB";
    }

    private String operationName(JoinPoint joinPoint) {
        String className = ClassUtils.getUserClass(joinPoint.getTarget()).getSimpleName();
        return className + "#" + joinPoint.getSignature().getName();
    }

    private String status(Throwable failure) {
        if (failure == null) {
            return "SUCCESS";
        }
        if (failure instanceof com.aircas.ptr.foundry.common.exception.BusinessException businessException
                && (businessException.getHttpStatus().value() == 401
                || businessException.getHttpStatus().value() == 403)) {
            return "DENIED";
        }
        return "FAIL";
    }

    private String serializeArguments(JoinPoint joinPoint) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            String[] names = signature.getParameterNames();
            Object[] values = joinPoint.getArgs();
            Map<String, Object> params = new LinkedHashMap<>();
            for (int i = 0; i < values.length; i++) {
                String name = names != null && i < names.length && names[i] != null
                        ? names[i] : "arg" + i;
                params.put(name, sanitize(values[i], name));
            }
            String result = objectMapper.writeValueAsString(params);
            return limit(result, PARAMS_LIMIT);
        } catch (Exception e) {
            return null;
        }
    }

    private Object sanitize(Object value, String fieldName) {
        if (value == null || isSensitive(fieldName)) {
            return isSensitive(fieldName) ? "***" : null;
        }
        if (value instanceof MultipartFile file) {
            return Map.of("fileName", file.getOriginalFilename(),
                    "fileSize", file.getSize(), "contentType", file.getContentType());
        }
        if (value instanceof byte[]) {
            return "[binary:" + ((byte[]) value).length + " bytes]";
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            List<Object> values = new java.util.ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                values.add(sanitize(Array.get(value, i), fieldName));
            }
            return values;
        }
        if (value instanceof String text) {
            String trimmed = text.trim();
            if ((trimmed.startsWith("{") && trimmed.endsWith("}"))
                    || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
                try {
                    JsonNode parsed = objectMapper.readTree(trimmed);
                    redact(parsed);
                    return parsed;
                } catch (Exception ignored) {
                    // 普通文本参数继续按文本保存。
                }
            }
            if (text.length() > 4096) {
                return text.substring(0, 4096) + "...(truncated)";
            }
        }
        try {
            JsonNode node = objectMapper.valueToTree(value);
            redact(node);
            return node;
        } catch (Exception ignored) {
            return String.valueOf(value);
        }
    }

    private void redact(JsonNode node) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                if (isSensitive(entry.getKey())) {
                    ((com.fasterxml.jackson.databind.node.ObjectNode) node).put(entry.getKey(), "***");
                } else {
                    redact(entry.getValue());
                }
            }
        } else if (node.isArray()) {
            node.forEach(this::redact);
        }
    }

    private boolean isSensitive(String name) {
        String key = name == null ? "" : name.toLowerCase(Locale.ROOT);
        return key.contains("password") || key.contains("token") || key.contains("secret")
                || key.contains("apikey") || key.contains("openapikey")
                || key.equals("authorization") || key.equals("cookie");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "...(truncated)";
    }

    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        return attributes instanceof ServletRequestAttributes servletAttributes
                ? servletAttributes.getRequest() : null;
    }
}
