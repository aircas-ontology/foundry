package com.aircas.ptr.foundry.ontology.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 权限判断统一使用的请求路径工具：去掉 servlet context-path，避免部署前缀影响路径匹配。
 */
public final class RequestPathUtil {

    private RequestPathUtil() {
    }

    public static String currentPath(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String uri = request.getRequestURI();
        if (uri == null || uri.isBlank()) {
            return "";
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && !"/".equals(contextPath)
                && (uri.equals(contextPath) || uri.startsWith(contextPath + "/"))) {
            String path = uri.substring(contextPath.length());
            return path.isEmpty() ? "/" : path;
        }
        return uri;
    }
}
