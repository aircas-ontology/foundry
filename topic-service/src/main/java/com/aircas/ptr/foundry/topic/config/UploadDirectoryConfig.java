package com.aircas.ptr.foundry.topic.config;

import com.aircas.ptr.foundry.topic.service.support.UploadFileStorage;
import org.apache.catalina.Context;
import org.apache.catalina.Host;
import org.apache.catalina.Wrapper;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.servlets.DefaultServlet;
import org.apache.catalina.startup.Tomcat;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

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
}
