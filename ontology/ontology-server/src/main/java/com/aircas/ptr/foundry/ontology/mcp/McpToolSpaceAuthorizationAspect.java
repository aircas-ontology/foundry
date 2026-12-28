package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.context.OntologyLogContext;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Parameter;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * MCP 工具入口的统一空间授权。
 *
 * <p>空间相关工具在 {@link McpToolPermissionRegistry} 中声明资源类型与读写操作：
 * 必须先传入明确的 spaceId（直接参数或入参 JSON/DTO 顶层字段），切面校验空间权限后，
 * 再校验入参中的对象/关系/属性/数据源/容器/调度等资源确实属于该空间。
 * 未登记的平台级或全局工具沿用可见空间检查。</p>
 */
@Aspect
@Component
public class McpToolSpaceAuthorizationAspect {

    private final ObjectMapper objectMapper;
    private final SpaceAccessGuard spaceAccessGuard;
    private final AuthorizationService authorizationService;

    public McpToolSpaceAuthorizationAspect(ObjectMapper objectMapper, SpaceAccessGuard spaceAccessGuard,
                                           AuthorizationService authorizationService) {
        this.objectMapper = objectMapper;
        this.spaceAccessGuard = spaceAccessGuard;
        this.authorizationService = authorizationService;
    }

    @Around("@annotation(org.springframework.ai.tool.annotation.Tool)")
    public Object authorizeTool(ProceedingJoinPoint joinPoint) throws Throwable {
        var userContext = UserContextHolder.get();
        if (userContext == null || userContext.getUserId() == null) {
            throw new BusinessException("MCP 工具调用缺少用户身份",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String className = ClassUtils.getUserClass(joinPoint.getTarget()).getSimpleName();
        String methodName = signature.getMethod().getName();
        if (McpToolPermissionRegistry.isUserOnly(className, methodName)) {
            if (McpToolPermissionRegistry.isUserOnlyWrite(className, methodName)) {
                OntologyLogContext.markWrite(null, null);
            }
            return joinPoint.proceed();
        }
        McpToolPermissionRegistry.Requirement requirement =
                McpToolPermissionRegistry.find(className, methodName);
        if (requirement == null) {
            if (spaceAccessGuard.unrestricted()) {
                return joinPoint.proceed();
            }
            authorizeArguments(joinPoint);
            return joinPoint.proceed();
        }
        authorizeStrict(joinPoint, requirement);
        return joinPoint.proceed();
    }

    private void authorizeStrict(ProceedingJoinPoint joinPoint, McpToolPermissionRegistry.Requirement requirement) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();
        Object[] arguments = joinPoint.getArgs();
        Set<Integer> spaceIds = new LinkedHashSet<>();
        for (int i = 0; i < arguments.length; i++) {
            collectSpaceIds(parameters[i].getName(), arguments[i], spaceIds);
        }
        if (spaceIds.isEmpty()) {
            throw new BusinessException("MCP 工具调用必须传入空间 id（spaceId）",
                    ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
        if (spaceIds.size() > 1) {
            throw new BusinessException("MCP 工具调用参数中的空间 ID 不一致",
                    ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
        int spaceId = spaceIds.iterator().next();
        authorizationService.requireSpacePermission(spaceId, requirement.type(), requirement.operation());

        for (int i = 0; i < arguments.length; i++) {
            checkStrictArgument(parameters[i].getName(), arguments[i], spaceId, requirement);
        }
        if (requirement.type() == AuthorizationService.ResourceType.SCHEDULE) {
            checkScheduleOwnership(joinPoint, spaceId);
        }
    }

    private void collectSpaceIds(String parameterName, Object argument, Set<Integer> spaceIds) {
        if (argument == null) {
            return;
        }
        if (isSpaceIdName(parameterName) && argument instanceof Number number) {
            spaceIds.add(number.intValue());
            return;
        }
        if (argument instanceof CharSequence text) {
            String value = text.toString().trim();
            if (value.startsWith("{") || value.startsWith("[")) {
                try {
                    collectSpaceIdsFromNode(objectMapper.readTree(value), spaceIds);
                } catch (JsonProcessingException ignored) {
                    // JSON 格式错误由具体工具报告；若还有显式 spaceId 参数则不在这里拦截。
                }
            }
            return;
        }
        if (isSimpleValue(argument) || argument instanceof MultipartFile) {
            return;
        }
        try {
            collectSpaceIdsFromNode(objectMapper.valueToTree(argument), spaceIds);
        } catch (IllegalArgumentException ignored) {
            // 无法转换的参数对象交由具体工具处理。
        }
    }

    private void collectSpaceIdsFromNode(JsonNode node, Set<Integer> spaceIds) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(item -> collectSpaceIdsFromNode(item, spaceIds));
            return;
        }
        if (!node.isObject()) {
            return;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode value = field.getValue();
            if (isSpaceIdName(field.getKey()) && isIntegerValue(value)) {
                spaceIds.add(integerValue(value));
            } else {
                collectSpaceIdsFromNode(value, spaceIds);
            }
        }
    }

    private void checkStrictArgument(String parameterName, Object argument, int spaceId,
                                     McpToolPermissionRegistry.Requirement requirement) {
        if (argument == null) {
            return;
        }
        if (argument instanceof CharSequence text) {
            String value = text.toString().trim();
            if (value.startsWith("{") || value.startsWith("[")) {
                try {
                    inspectNodeStrict(parameterName, objectMapper.readTree(value), spaceId, requirement);
                    return;
                } catch (JsonProcessingException ignored) {
                    // 交给具体工具报告 JSON 格式错误。
                }
            }
            checkNamedText(parameterName, text.toString(), spaceId);
            return;
        }
        if (argument instanceof Number number) {
            checkNamedNumber(parameterName, number.intValue(), spaceId);
            return;
        }
        if (isSimpleValue(argument) || argument instanceof MultipartFile) {
            return;
        }
        try {
            inspectNodeStrict(parameterName, objectMapper.valueToTree(argument), spaceId, requirement);
        } catch (IllegalArgumentException ignored) {
            // 无法转换的参数对象交给具体工具处理。
        }
    }

    private void inspectNodeStrict(String fieldName, JsonNode node, int spaceId,
                                   McpToolPermissionRegistry.Requirement requirement) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(item -> {
                if (item.isTextual()) {
                    checkNamedText(fieldName, item.textValue(), spaceId);
                } else if (item.isIntegralNumber() && item.canConvertToInt()) {
                    checkNamedNumber(fieldName, item.intValue(), spaceId);
                } else {
                    inspectNodeStrict(fieldName, item, spaceId, requirement);
                }
            });
            return;
        }
        if (node.isTextual()) {
            checkNamedText(fieldName, node.textValue(), spaceId);
            return;
        }
        if (node.isIntegralNumber() && node.canConvertToInt()) {
            checkNamedNumber(fieldName, node.intValue(), spaceId);
            return;
        }
        if (!node.isObject()) {
            return;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String key = field.getKey();
            JsonNode value = field.getValue();
            if (isSpaceIdName(key) && isIntegerValue(value)) {
                if (integerValue(value) != spaceId) {
                    throw new BusinessException("MCP 工具调用参数中的空间 ID 不一致",
                            ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
                }
            } else if (isDatasourceIdName(key) && isIntegerValue(value)) {
                spaceAccessGuard.requireAvailableDatasourceInSpace(integerValue(value), spaceId);
            } else if (isContainerKeyName(key)) {
                inspectTextValues(value, text -> spaceAccessGuard.requireContainerInSpace(text, spaceId));
            } else if (isGroupIdName(key)) {
                inspectTextValues(value, text -> spaceAccessGuard.requireGroupInSpace(text, spaceId));
            } else if (isOntologyIdentifierName(key) || isResourceIdentifierName(key)) {
                inspectTextValues(value, text -> spaceAccessGuard.requireIdentifierInSpace(text, spaceId));
            } else {
                inspectNodeStrict(key, value, spaceId, requirement);
            }
        }
    }

    private void checkNamedNumber(String name, int value, int spaceId) {
        if (isDatasourceIdName(name)) {
            spaceAccessGuard.requireAvailableDatasourceInSpace(value, spaceId);
        }
    }

    private void checkNamedText(String name, String text, int spaceId) {
        if (isOntologyIdentifierName(name) || isResourceIdentifierName(name)) {
            spaceAccessGuard.requireIdentifierInSpace(text, spaceId);
        } else if (isContainerKeyName(name)) {
            spaceAccessGuard.requireContainerInSpace(text, spaceId);
        } else if (isGroupIdName(name)) {
            spaceAccessGuard.requireGroupInSpace(text, spaceId);
        }
    }

    private void checkScheduleOwnership(ProceedingJoinPoint joinPoint, int spaceId) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();
        Object[] arguments = joinPoint.getArgs();
        Long id = null;
        String type = null;
        for (int i = 0; i < arguments.length; i++) {
            String name = normalize(parameters[i].getName());
            Object argument = arguments[i];
            if ("id".equals(name) && argument instanceof Number number) {
                id = number.longValue();
            } else if ("type".equals(name) && argument instanceof CharSequence text) {
                type = text.toString();
            } else if (argument instanceof CharSequence text) {
                String value = text.toString().trim();
                if (value.startsWith("{")) {
                    try {
                        JsonNode node = objectMapper.readTree(value);
                        if (node.has("id") && node.get("id").canConvertToLong()) {
                            id = node.get("id").asLong();
                        }
                        if (node.has("type") && node.get("type").isTextual()) {
                            type = node.get("type").textValue();
                        }
                    } catch (JsonProcessingException ignored) {
                        // 具体工具负责报告 JSON 格式错误。
                    }
                }
            }
        }
        spaceAccessGuard.requireScheduleInSpace(id, type, spaceId);
    }

    private void authorizeArguments(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();
        Object[] arguments = joinPoint.getArgs();
        for (int i = 0; i < arguments.length; i++) {
            checkArgument(parameters[i].getName(), arguments[i]);
        }
    }

    private void checkArgument(String parameterName, Object argument) {
        if (argument == null) {
            return;
        }
        if (argument instanceof CharSequence text
                && inspectJsonString(parameterName, text.toString())) {
            return;
        }
        if (isSpaceIdName(parameterName) && argument instanceof Number number) {
            spaceAccessGuard.requireSpace(number.intValue());
            return;
        }
        if (isDatasourceIdName(parameterName) && argument instanceof Number number) {
            spaceAccessGuard.requireDatasource(number.intValue());
            return;
        }
        if (isOntologyIdentifierName(parameterName) && argument instanceof CharSequence text) {
            spaceAccessGuard.requireOntology(text.toString());
            return;
        }
        if (isLinkIdentifierName(parameterName) && argument instanceof CharSequence text) {
            spaceAccessGuard.requireLink(text.toString());
            return;
        }
        if (isSimpleValue(argument) || argument instanceof MultipartFile) {
            return;
        }
        inspectNode(objectMapper.valueToTree(argument));
    }

    private boolean inspectJsonString(String parameterName, String text) {
        String value = text.trim();
        if (!(value.startsWith("{") || value.startsWith("["))) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(value);
            inspectNode(node);
            String semanticName = stripJsonSuffix(parameterName);
            if (isOntologyIdentifierName(semanticName)) {
                inspectTextValues(node, spaceAccessGuard::requireOntology);
            } else if (isLinkIdentifierName(semanticName)) {
                inspectTextValues(node, spaceAccessGuard::requireLink);
            }
            return true;
        } catch (JsonProcessingException ignored) {
            // 具体 MCP 工具负责报告格式错误；权限切面只检查能够解析的 JSON。
            return false;
        }
    }

    private void inspectNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(this::inspectNode);
            return;
        }
        if (!node.isObject()) {
            return;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode value = field.getValue();
            if (isSpaceIdName(field.getKey()) && isIntegerValue(value)) {
                spaceAccessGuard.requireSpace(integerValue(value));
            } else if (isDatasourceIdName(field.getKey()) && isIntegerValue(value)) {
                spaceAccessGuard.requireDatasource(integerValue(value));
            } else if (isOntologyIdentifierName(field.getKey())) {
                inspectTextValues(value, spaceAccessGuard::requireOntology);
            } else if (isLinkIdentifierName(field.getKey())) {
                inspectTextValues(value, spaceAccessGuard::requireLink);
            } else {
                inspectNode(value);
            }
        }
    }

    private boolean isSpaceIdName(String name) {
        if (name == null) {
            return false;
        }
        String normalized = name.replace("_", "").toLowerCase(Locale.ROOT);
        return normalized.endsWith("spaceid");
    }

    private boolean isDatasourceIdName(String name) {
        return normalize(name).equals("datasourceid");
    }

    private boolean isContainerKeyName(String name) {
        return normalize(name).equals("containerkey");
    }

    private boolean isGroupIdName(String name) {
        return normalize(name).equals("groupid");
    }

    private boolean isOntologyIdentifierName(String name) {
        String normalized = normalize(name);
        return normalized.equals("ontologyid")
                || (normalized.contains("ontology")
                && (normalized.contains("uniqueidentifier") || normalized.endsWith("identifier")
                || normalized.endsWith("identifiers")));
    }

    private boolean isLinkIdentifierName(String name) {
        String normalized = normalize(name);
        return normalized.contains("link")
                && (normalized.contains("uniqueidentifier") || normalized.contains("uniqidentifier"));
    }

    private boolean isResourceIdentifierName(String name) {
        String normalized = normalize(name);
        return normalized.contains("uniqueidentifier")
                || normalized.contains("uniqidentifier")
                || normalized.equals("ontologyidentifier")
                || normalized.equals("ontologyidentifiers")
                || normalized.endsWith("identifiersjson");
    }

    private String normalize(String name) {
        return name == null ? "" : name.replace("_", "").toLowerCase(Locale.ROOT);
    }

    private String stripJsonSuffix(String name) {
        String normalized = normalize(name);
        return normalized.endsWith("json")
                ? normalized.substring(0, normalized.length() - "json".length())
                : normalized;
    }

    private boolean isIntegerValue(JsonNode value) {
        if (value.isIntegralNumber()) {
            return value.canConvertToInt();
        }
        if (!value.isTextual()) {
            return false;
        }
        try {
            Integer.parseInt(value.textValue().trim());
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private int integerValue(JsonNode value) {
        return value.isIntegralNumber() ? value.intValue() : Integer.parseInt(value.textValue().trim());
    }

    private void inspectTextValues(JsonNode value, java.util.function.Consumer<String> checker) {
        if (value.isTextual()) {
            checker.accept(value.textValue());
        } else if (value.isArray()) {
            value.forEach(item -> {
                if (item.isTextual()) {
                    checker.accept(item.textValue());
                }
            });
        }
    }

    private boolean isSimpleValue(Object value) {
        return value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character
                || value.getClass().isEnum();
    }

}
