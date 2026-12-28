package com.aircas.ptr.foundry.ontology.context;

import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 当前请求中已经触发的写权限操作。
 *
 * <p>权限校验发生在业务方法之前，日志需要等业务方法结束后再落库，
 * 因此先把权限资源和空间放到请求属性中，再由统一切面记录最终结果。</p>
 */
public final class OntologyLogContext {

    public static final String REQUEST_ATTRIBUTE = OntologyLogContext.class.getName();

    private OntologyLogContext() {
    }

    public record Marker(AuthorizationService.ResourceType resourceType, Integer spaceId,
                         boolean adminWrite) {
    }

    public static void markWrite(AuthorizationService.ResourceType resourceType, Integer spaceId) {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return;
        }
        if (request.getAttribute(REQUEST_ATTRIBUTE) == null) {
            request.setAttribute(REQUEST_ATTRIBUTE, new Marker(resourceType, spaceId, false));
        }
    }

    public static void markAdminWrite() {
        HttpServletRequest request = currentRequest();
        if (request == null || request.getAttribute(REQUEST_ATTRIBUTE) != null) {
            return;
        }
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method)) {
            return;
        }
        request.setAttribute(REQUEST_ATTRIBUTE, new Marker(null, null, true));
    }

    public static Marker get() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        Object value = request.getAttribute(REQUEST_ATTRIBUTE);
        return value instanceof Marker marker ? marker : null;
    }

    private static HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        return attributes instanceof ServletRequestAttributes servletAttributes
                ? servletAttributes.getRequest() : null;
    }
}
