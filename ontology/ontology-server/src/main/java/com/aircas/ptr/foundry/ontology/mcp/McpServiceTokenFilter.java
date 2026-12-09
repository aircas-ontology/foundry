package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.config.SpaceBindingProperties;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.common.Constants;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;

import java.io.IOException;

/**
 * MCP 认证过滤器：固定服务令牌用于确认调用方；请求携带动态用户令牌时，解析并建立用户上下文。
 *
 * <p>MCP 客户端在安装/建连阶段发出的 initialize、tools/list 等请求没有网页用户上下文，
 * 因此用户令牌是可选的；真正执行工具时由 {@link McpToolSpaceAuthorizationAspect} 强制要求用户身份。
 * 这样 MCP 配置只需固定服务令牌，同时仍能在 tools/call 阶段按网页用户及其绑定空间鉴权。</p>
 */
public class McpServiceTokenFilter implements Filter {

    private static final String SERVICE_TOKEN_KEY = "token";

    private final String serviceToken;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final SpaceBindingProperties spaceBindingProperties;

    public McpServiceTokenFilter(String serviceToken, JwtUtil jwtUtil, UserMapper userMapper,
                                 SpaceBindingProperties spaceBindingProperties) {
        this.serviceToken = serviceToken;
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.spaceBindingProperties = spaceBindingProperties;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        try {
            String callerToken = req.getParameter(SERVICE_TOKEN_KEY);
            if (callerToken == null || callerToken.isBlank()) {
                callerToken = req.getHeader(SERVICE_TOKEN_KEY);
            }
            if (serviceToken == null || serviceToken.isBlank() || !serviceToken.equals(callerToken)) {
                writeUnauthorized(resp, "MCP 服务令牌无效");
                return;
            }

            String accessToken = req.getHeader(Constants.ACCESS_TOKEN_HEADER);
            if (accessToken == null || accessToken.isBlank()) {
                accessToken = req.getHeader("Authorization");
            }
            // 安装/握手和工具发现阶段没有网页用户令牌，只校验固定服务令牌并继续。
            // 无身份的真实工具调用会被 McpToolSpaceAuthorizationAspect 拒绝。
            if (accessToken == null || accessToken.isBlank()) {
                chain.doFilter(request, response);
                return;
            }
            if (!jwtUtil.validateAccessToken(accessToken)) {
                writeUnauthorized(resp, "MCP 用户令牌无效");
                return;
            }

            var userContext = jwtUtil.parseUserContext(accessToken);
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, userContext.getUsername()));
            if (user == null || !user.getId().equals(userContext.getUserId())) {
                writeUnauthorized(resp, "MCP 用户不存在或令牌身份不一致");
                return;
            }

            // null 保留原有语义：未绑定用户不限制空间。
            userContext.setSpaceId(spaceBindingProperties.resolveSpaceId(user.getUsername()));
            UserContextHolder.set(userContext);
            chain.doFilter(request, response);
        } finally {
            // Servlet 工作线程会复用，必须清理，避免后续请求串用上一个用户身份。
            UserContextHolder.clear();
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\"}");
    }
}
