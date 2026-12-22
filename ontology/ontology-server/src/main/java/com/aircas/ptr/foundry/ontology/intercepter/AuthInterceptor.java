package com.aircas.ptr.foundry.ontology.intercepter;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.config.SpaceBindingProperties;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.common.Constants;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.enums.UserTypeEnum;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    private final UserMapper userMapper;

    private final SpaceBindingProperties spaceBindingProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type," + Constants.ACCESS_TOKEN_HEADER
                + "," + Constants.OPEN_API_KEY_HEADER);
        response.setHeader("Access-Control-Max-Age", "3600");

        // 放行 CORS 预检，避免 OPTIONS 被拦截导致前端报跨域
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String accessToken = request.getHeader(Constants.ACCESS_TOKEN_HEADER);
        if (accessToken == null || accessToken.isBlank()) {
            String apiKey = request.getHeader(Constants.OPEN_API_KEY_HEADER);
            if (apiKey != null && !apiKey.isBlank()) {
                if (!request.getRequestURI().startsWith("/openapi/")) {
                    throw new BusinessException("OpenAPI Key 只能访问 /openapi/** 接口",
                            ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
                }
                authenticateOpenApiKey(apiKey.trim());
                return true;
            }
        }
        if (!jwtUtil.validateAccessToken(accessToken)) {
            throw new BusinessException("未认证或token无效", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
        UserContextDTO userContext = jwtUtil.parseUserContext(accessToken);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, userContext.getUsername()));

        PreconditionUtils.checkNotNull(user, "用户不存在");
        PreconditionUtils.checkArgument(!UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType()),
                "OpenAPI 用户不能使用 JWT 登录", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        userContext.setUserId(user.getId());
        userContext.setOpenApi(false);
        // 回填配置中的绑定空间：配置了的用户只能访问该空间，未配置则不限制
        userContext.setSpaceId(spaceBindingProperties.resolveSpaceId(user.getUsername()));
        UserContextHolder.set(userContext);
        return true;
    }

    private void authenticateOpenApiKey(String secret) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getOpenapiKey, secret));
        PreconditionUtils.checkArgument(user != null
                        && UserTypeEnum.OPENAPI_USER.getValue().equalsIgnoreCase(user.getUserType()),
                "OpenAPI Key 无效", ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        UserContextDTO context = UserContextDTO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .openApi(true)
                .spaceId(spaceBindingProperties.resolveSpaceId(user.getUsername()))
                .build();
        UserContextHolder.set(context);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContextHolder.clear();
    }
}
