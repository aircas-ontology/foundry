package com.aircas.ptr.foundry.ontology.config;

import com.aircas.ptr.foundry.ontology.intercepter.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 异步执行器回调没有用户 JWT；产品规则允许其绕过用户登录拦截器，
                        // 控制器有意不加空间权限注解，也不作为 MCP/OpenAPI 工具开放。
                        "/function/callback",
                        "/user/login",
                        // MCP 端点由 McpServiceTokenFilter 做服务令牌校验，不走用户 JWT 拦截器。
                        // /mcp：Streamable HTTP 单端点；/sse、/mcp/message：旧 HTTP+SSE 传输。
                        "/mcp",
                        "/sse",
                        "/mcp/message",
                        "/doc.html",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/webjars/**",
                        "/error",
                        "/favicon.ico");
    }
}
