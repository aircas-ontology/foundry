package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Parameter;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * MCP 工具入口的统一空间授权。
 *
 * <p>绑定用户只能调用其绑定空间；未绑定用户沿用历史语义，可访问全部空间。
 * 检查覆盖方法参数及嵌套 DTO 中以 spaceId 结尾的字段。</p>
 */
@Aspect
@Component
public class McpToolSpaceAuthorizationAspect {

    private final ObjectMapper objectMapper;
    private final SpaceAccessGuard spaceAccessGuard;

    public McpToolSpaceAuthorizationAspect(ObjectMapper objectMapper, SpaceAccessGuard spaceAccessGuard) {
        this.objectMapper = objectMapper;
        this.spaceAccessGuard = spaceAccessGuard;
    }

    @Around("@annotation(org.springframework.ai.tool.annotation.Tool)")
    public Object authorizeTool(ProceedingJoinPoint joinPoint) throws Throwable {
        var userContext = UserContextHolder.get();
        if (userContext == null) {
            throw new BusinessException("MCP 工具调用缺少用户身份",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }

        authorizeArguments(joinPoint, userContext.getSpaceId());
        return joinPoint.proceed();
    }

    private void authorizeArguments(ProceedingJoinPoint joinPoint, Integer boundSpaceId) {
        // null 保留历史语义：未绑定用户可以访问全部空间。
        if (boundSpaceId == null) {
            return;
        }
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();
        Object[] arguments = joinPoint.getArgs();
        for (int i = 0; i < arguments.length; i++) {
            checkArgument(parameters[i].getName(), arguments[i], boundSpaceId);
        }
    }

    private void checkArgument(String parameterName, Object argument, Integer boundSpaceId) {
        if (argument == null) {
            return;
        }
        if (argument instanceof CharSequence text
                && inspectJsonString(parameterName, text.toString(), boundSpaceId)) {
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
        inspectNode(objectMapper.valueToTree(argument), boundSpaceId);
    }

    private boolean inspectJsonString(String parameterName, String text, Integer boundSpaceId) {
        String value = text.trim();
        if (!(value.startsWith("{") || value.startsWith("["))) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(value);
            inspectNode(node, boundSpaceId);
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

    private void inspectNode(JsonNode node, Integer boundSpaceId) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(child -> inspectNode(child, boundSpaceId));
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
                inspectNode(value, boundSpaceId);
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

    private boolean isOntologyIdentifierName(String name) {
        String normalized = normalize(name);
        return normalized.contains("ontology")
                && (normalized.contains("uniqueidentifier") || normalized.endsWith("identifier")
                || normalized.endsWith("identifiers"));
    }

    private boolean isLinkIdentifierName(String name) {
        String normalized = normalize(name);
        return normalized.contains("link")
                && (normalized.contains("uniqueidentifier") || normalized.contains("uniqidentifier"));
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
