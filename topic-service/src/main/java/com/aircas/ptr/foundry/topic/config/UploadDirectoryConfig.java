package com.aircas.ptr.foundry.topic.config;

import com.aircas.ptr.foundry.topic.service.support.UploadFileStorage;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.catalina.Context;
import org.apache.catalina.Host;
import org.apache.catalina.Wrapper;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.servlets.DefaultServlet;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 把本地 upload 目录映射到端口根路径 /upload，不走 /topic 上下文。
 * 例如 http://172.16.18.58:37004/upload/11.txt
 */
@Component
public class UploadDirectoryConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    private static final String CONTEXT_PATH = "/upload";

    private final UploadFileStorage uploadFileStorage;

    public UploadDirectoryConfig(UploadFileStorage uploadFileStorage) {
        this.uploadFileStorage = uploadFileStorage;
    }

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        factory.addContextCustomizers(this::mapUploadDirectory);
    }

    private void mapUploadDirectory(Context context) {
        if (!(context.getParent() instanceof Host host) || host.findChild(CONTEXT_PATH) != null) {
            return;
        }
        Path directory = uploadFileStorage.directory();
        StandardContext upload = new StandardContext();
        upload.setPath(CONTEXT_PATH);
        upload.setDocBase(directory.toString());
        upload.addLifecycleListener(new Tomcat.FixContextListener());
        Wrapper servlet = Tomcat.addServlet(upload, "default", new DefaultServlet());
        servlet.addInitParameter("listings", "false");
        servlet.addInitParameter("readonly", "true");
        servlet.addInitParameter("fileEncoding", "UTF-8");
        servlet.setLoadOnStartup(1);
        upload.addServletMappingDecoded("/", "default");
        addCorsFilter(upload);
        upload.addMimeMapping("txt", "text/plain");
        upload.addMimeMapping("pdf", "application/pdf");
        upload.addMimeMapping("png", "image/png");
        upload.addMimeMapping("jpg", "image/jpeg");
        upload.addMimeMapping("jpeg", "image/jpeg");
        upload.addMimeMapping("doc", "application/msword");
        upload.addMimeMapping("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        upload.addMimeMapping("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        host.addChild(upload);
    }

    /**
     * /upload 是独立 Tomcat 上下文，不经过 Spring MVC，全局 CorsConfig 覆盖不到。
     * 回写请求来源，与全局跨域策略一致，页面才能直接读取映射出的文件。
     */
    private void addCorsFilter(StandardContext upload) {
        FilterDef filterDef = new FilterDef();
        filterDef.setFilterName("uploadCors");
        filterDef.setFilter(new UploadCorsFilter());
        upload.addFilterDef(filterDef);

        FilterMap filterMap = new FilterMap();
        filterMap.setFilterName("uploadCors");
        filterMap.addURLPattern("/*");
        filterMap.setDispatcher(DispatcherType.REQUEST.name());
        upload.addFilterMap(filterMap);
    }

    private static final class UploadCorsFilter implements Filter {

        @Override
        public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            HttpServletRequest httpRequest = (HttpServletRequest) request;
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            String origin = httpRequest.getHeader("Origin");
            if (origin != null && !origin.isBlank()) {
                httpResponse.setHeader("Access-Control-Allow-Origin", origin);
                httpResponse.setHeader("Vary", "Origin");
                httpResponse.setHeader("Access-Control-Allow-Credentials", "true");
                httpResponse.setHeader("Access-Control-Allow-Methods", "GET,HEAD,OPTIONS");
                httpResponse.setHeader("Access-Control-Allow-Headers", "*");
                httpResponse.setHeader("Access-Control-Max-Age", "3600");
            }
            if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
                httpResponse.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }
            chain.doFilter(request, response);
        }
    }
}
