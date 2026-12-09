package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.topic.TopicServerApplication;
import com.aircas.ptr.foundry.topic.config.UploadProperties;
import org.apache.commons.lang3.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 原始文件存放在 topic.jar 同级的 upload 目录。从 IDE 启动时使用当前工作目录。
 * 目录映射到本次请求的主机端口下，例如 {@code http://172.16.28.76:37004/upload/文件名}。
 */
@Component
public class UploadFileStorage {

    private final UploadProperties properties;

    public UploadFileStorage(UploadProperties properties) {
        this.properties = properties;
    }

    public Path save(MultipartFile file, String preferredName) {
        Path directory = directory();
        String storedName = availableName(directory, preferredName);
        Path target = directory.resolve(storedName).normalize();
        if (!target.startsWith(directory)) {
            throw new BusinessException("文件名称不合法", HttpStatus.BAD_REQUEST);
        }
        try {
            file.transferTo(target);
            return target;
        } catch (IOException ex) {
            throw new BusinessException("文件保存失败", HttpStatus.BAD_REQUEST);
        }
    }

    public String publicUrl(String storedName) {
        String base = StringUtils.removeEnd(requestBaseUrl(), "/");
        if (base.isEmpty()) {
            throw new BusinessException("文件访问地址未配置", HttpStatus.BAD_REQUEST);
        }
        String url = base + "/upload/" + UriUtils.encodePathSegment(storedName, StandardCharsets.UTF_8);
        if (url.length() > 1024) {
            throw new BusinessException("文件访问地址最长1024个字符", HttpStatus.BAD_REQUEST);
        }
        return url;
    }

    public void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 保存失败后的清理不影响原始错误返回
        }
    }

    private String requestBaseUrl() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String scheme = request.getScheme();
            int port = request.getServerPort();
            boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                    || ("https".equalsIgnoreCase(scheme) && port == 443);
            return scheme + "://" + request.getServerName() + (defaultPort ? "" : ":" + port);
        }
        return StringUtils.trimToEmpty(properties.getPublicBaseUrl());
    }

    public Path directory() {
        Path base = jarDirectory();
        Path upload = base.resolve("upload").toAbsolutePath().normalize();
        try {
            Files.createDirectories(upload);
            return upload;
        } catch (IOException ex) {
            throw new BusinessException("上传目录创建失败", HttpStatus.BAD_REQUEST);
        }
    }

    private String availableName(Path directory, String fileName) {
        if (!Files.exists(directory.resolve(fileName))) {
            return fileName;
        }
        int dot = fileName.lastIndexOf('.');
        String stem = dot > 0 ? fileName.substring(0, dot) : fileName;
        String extension = dot > 0 ? fileName.substring(dot) : "";
        for (int index = 2; index < 10000; index++) {
            String candidate = stem + "_" + index + extension;
            if (!Files.exists(directory.resolve(candidate))) {
                return candidate;
            }
        }
        throw new BusinessException("同名文件过多", HttpStatus.BAD_REQUEST);
    }

    private Path jarDirectory() {
        try {
            URI uri = TopicServerApplication.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path source = Path.of(uri).toAbsolutePath().normalize();
            if (Files.isRegularFile(source)) {
                return source.getParent();
            }
        } catch (Exception ignored) {
            // 无法定位 jar 时退回启动目录
        }
        return Path.of("").toAbsolutePath().normalize();
    }
}
