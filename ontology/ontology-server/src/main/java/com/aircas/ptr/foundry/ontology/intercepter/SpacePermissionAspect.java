package com.aircas.ptr.foundry.ontology.intercepter;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.utils.RequestPathUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.beans.Introspector;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 控制器层空间权限切面。优先使用请求显式携带的 spaceId；
 * 未携带时根据对象、关系、函数、行为或调度资源标识反查所属空间，无法确定空间则拒绝访问。
 * 创建新空间等没有目标 spaceId 的接口由其业务服务负责授权。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class SpacePermissionAspect {

    private static final List<String> SPACE_ID_PROPERTIES =
            List.of("spaceId", "ontologySpaceId", "targetSpaceId", "parentSpaceId");

    private final AuthorizationService authorizationService;

    @Around("@within(com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission)"
            + " || @annotation(com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission)")
    public Object check(ProceedingJoinPoint joinPoint) throws Throwable {
        RequireSpacePermission annotation = resolveAnnotation(joinPoint);
        if (annotation == null) {
            return joinPoint.proceed();
        }
        HttpServletRequest request = currentRequest();
        if (request == null || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return joinPoint.proceed();
        }
        AuthorizationService.Operation operation = annotation.operation() == AuthorizationService.Operation.AUTO
                ? (isRead(request.getMethod())
                ? AuthorizationService.Operation.READ : AuthorizationService.Operation.WRITE)
                : annotation.operation();
        AuthorizationService.ResourceType resourceType = resolveResourceType(annotation.value(), RequestPathUtil.currentPath(request));
        Map<String, List<String>> namedArguments = buildNamedArguments(joinPoint);
        Set<Integer> spaceIds = resolveSpaceIds(request, joinPoint);
        Integer spaceId = spaceIds.isEmpty() ? null : spaceIds.iterator().next();
        if (spaceId != null) {
            authorizationService.requireSpacePermission(spaceId, resourceType, operation);
            authorizationService.requireResourceBelongsToSpace(
                    spaceId, resourceType, request, joinPoint.getArgs(), namedArguments);
            return joinPoint.proceed();
        }
        var resolvedSpaceIds = authorizationService.resolveResourceSpaceIds(
                resourceType, request, joinPoint.getArgs(), namedArguments);
        if (resolvedSpaceIds.isEmpty()) {
            throw new BusinessException("无法确定请求空间，拒绝访问", ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
        }
        for (Integer resolvedSpaceId : resolvedSpaceIds) {
            authorizationService.requireSpacePermission(resolvedSpaceId, resourceType, operation);
        }
        return joinPoint.proceed();
    }

    private RequireSpacePermission resolveAnnotation(ProceedingJoinPoint joinPoint) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        RequireSpacePermission annotation = AnnotationUtils.findAnnotation(method, RequireSpacePermission.class);
        if (annotation != null) {
            return annotation;
        }
        return AnnotationUtils.findAnnotation(joinPoint.getTarget().getClass(), RequireSpacePermission.class);
    }

    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        return attributes instanceof ServletRequestAttributes servletAttributes
                ? servletAttributes.getRequest() : null;
    }

    private Set<Integer> resolveSpaceIds(HttpServletRequest request, ProceedingJoinPoint joinPoint) {
        Set<Integer> spaceIds = new LinkedHashSet<>();
        if (request != null) {
            for (String name : SPACE_ID_PROPERTIES) {
                String[] values = request.getParameterValues(name);
                if (values == null) {
                    continue;
                }
                for (String value : values) {
                    addSpaceId(spaceIds, value);
                }
            }
        }
        collectExplicitParameterSpaceIds(joinPoint, spaceIds);
        for (Object arg : joinPoint.getArgs()) {
            collectSpaceIdProperties(arg, spaceIds);
        }
        if (spaceIds.size() > 1) {
            throw new BusinessException("请求参数中的空间 ID 不一致", ResultCode.PARAM_ERROR, HttpStatus.BAD_REQUEST);
        }
        return spaceIds;
    }

    private void collectExplicitParameterSpaceIds(ProceedingJoinPoint joinPoint, Set<Integer> spaceIds) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        var parameters = method.getParameters();
        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < parameters.length && i < args.length; i++) {
            String name = null;
            var pathVariable = parameters[i].getAnnotation(PathVariable.class);
            if (pathVariable != null) {
                name = firstNonBlank(pathVariable.name(), pathVariable.value(), parameters[i].getName());
            }
            var requestParam = parameters[i].getAnnotation(RequestParam.class);
            if (name == null && requestParam != null) {
                name = firstNonBlank(requestParam.name(), requestParam.value(), parameters[i].getName());
            }
            if (name != null && SPACE_ID_PROPERTIES.contains(name) && args[i] instanceof Number number) {
                spaceIds.add(number.intValue());
            }
        }
    }

    private void collectSpaceIdProperties(Object arg, Set<Integer> spaceIds) {
        if (arg == null || arg instanceof CharSequence || arg instanceof Number
                || arg instanceof Boolean || arg instanceof Enum<?>
                || arg instanceof Collection<?> || arg.getClass().isArray()) {
            return;
        }
        try {
            for (var descriptor : Introspector.getBeanInfo(arg.getClass()).getPropertyDescriptors()) {
                if (descriptor.getReadMethod() == null || !SPACE_ID_PROPERTIES.contains(descriptor.getName())) {
                    continue;
                }
                Object value = descriptor.getReadMethod().invoke(arg);
                if (value instanceof Number number) {
                    spaceIds.add(number.intValue());
                } else if (value instanceof CharSequence text) {
                    addSpaceId(spaceIds, text.toString());
                }
            }
        } catch (Exception ignored) {
            // 参数对象无法读取时由后续空间解析/拒绝逻辑处理
        }
    }

    private void addSpaceId(Set<Integer> spaceIds, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        try {
            spaceIds.add(Integer.valueOf(value.trim()));
        } catch (NumberFormatException ignored) {
            // 非数字的 space 参数交给 Spring 参数绑定处理
        }
    }

    private Map<String, List<String>> buildNamedArguments(ProceedingJoinPoint joinPoint) {
        Map<String, List<String>> namedArguments = new LinkedHashMap<>();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        var parameters = method.getParameters();
        String[] parameterNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < args.length; i++) {
            String name = null;
            if (i < parameters.length) {
                var pathVariable = parameters[i].getAnnotation(PathVariable.class);
                if (pathVariable != null) {
                    name = firstNonBlank(pathVariable.name(), pathVariable.value());
                }
                var requestParam = parameters[i].getAnnotation(RequestParam.class);
                if (name == null && requestParam != null) {
                    name = firstNonBlank(requestParam.name(), requestParam.value());
                }
            }
            if (name == null && parameterNames != null && i < parameterNames.length) {
                name = parameterNames[i];
            }
            if (name == null || name.isBlank()) {
                continue;
            }
            List<String> values = namedArguments.computeIfAbsent(name, key -> new ArrayList<>());
            collectNamedValues(values, args[i]);
        }
        return namedArguments;
    }

    private void collectNamedValues(List<String> values, Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof CharSequence string) {
            if (!string.toString().isBlank()) {
                values.add(string.toString());
            }
            return;
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) {
            values.add(String.valueOf(value));
            return;
        }
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> collectNamedValues(values, item));
            return;
        }
        if (value instanceof Map<?, ?> map) {
            map.values().forEach(item -> collectNamedValues(values, item));
            return;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                collectNamedValues(values, Array.get(value, i));
            }
        }
    }

    private AuthorizationService.ResourceType resolveResourceType(
            AuthorizationService.ResourceType declared, String uri) {
        if (declared == AuthorizationService.ResourceType.ACTION
                && (uri.contains("scheduling") || uri.contains("schedule"))) {
            return AuthorizationService.ResourceType.SCHEDULE;
        }
        return declared;
    }

    private boolean isRead(String method) {
        return HttpMethod.GET.matches(method) || HttpMethod.HEAD.matches(method);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
