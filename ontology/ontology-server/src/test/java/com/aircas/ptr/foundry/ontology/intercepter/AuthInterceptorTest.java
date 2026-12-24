package com.aircas.ptr.foundry.ontology.intercepter;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.config.JwtProperties;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.common.Constants;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthInterceptorTest {

    private final JwtUtil jwtUtil = jwtUtil();
    private final UserMapper userMapper = mock(UserMapper.class);
    private final AuthInterceptor interceptor = new AuthInterceptor(jwtUtil, userMapper);

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void rejectsTokenFromDeletedUserWhenUsernameIsReused() {
        User oldUser = User.builder().id(7).username("alice").password("old-hash")
                .userType("SYSTEM_USER").build();
        MockHttpServletRequest request = tokenRequest(oldUser);
        when(userMapper.selectById(7)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));

        verify(userMapper).selectById(7);
        assertNull(UserContextHolder.get());
    }

    @Test
    void rejectsTokenIssuedBeforePasswordChange() {
        User oldUser = User.builder().id(7).username("alice").password("old-hash")
                .userType("SYSTEM_USER").build();
        MockHttpServletRequest request = tokenRequest(oldUser);
        when(userMapper.selectById(7)).thenReturn(User.builder().id(7).username("alice")
                .password("new-hash").userType("SYSTEM_USER").build());

        assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        assertNull(UserContextHolder.get());
    }

    @Test
    void acceptsTokenMatchingCurrentUserAndVersion() {
        User user = User.builder().id(7).username("alice").password("current-hash")
                .userType("SYSTEM_USER").build();
        MockHttpServletRequest request = tokenRequest(user);
        when(userMapper.selectById(7)).thenReturn(user);

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        assertEquals(7, UserContextHolder.get().getUserId());
    }

    private MockHttpServletRequest tokenRequest(User user) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/space");
        request.addHeader(Constants.ACCESS_TOKEN_HEADER, jwtUtil.generateTokens(UserContextDTO.builder()
                .userId(user.getId()).username(user.getUsername()).build(), user).getAccessToken());
        return request;
    }

    private JwtUtil jwtUtil() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("0123456789abcdef0123456789abcdef");
        properties.setAccessTokenExpireDays(365);
        return new JwtUtil(properties);
    }
}
