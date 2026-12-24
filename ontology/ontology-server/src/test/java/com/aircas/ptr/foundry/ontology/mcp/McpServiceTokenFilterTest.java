package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.config.McpUserBindingProperties;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class McpServiceTokenFilterTest {

    private static final String SERVICE_TOKEN = "service-token";

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final McpUserBindingProperties mcpUserBindingProperties = new McpUserBindingProperties();
    private final McpServiceTokenFilter filter = new McpServiceTokenFilter(
            SERVICE_TOKEN, jwtUtil, userMapper, mcpUserBindingProperties);

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void allowsHandshakeWithServiceTokenOnly() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", SERVICE_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(jwtUtil, never()).validateAccessToken(any());
        assertEquals(200, response.getStatus());
        assertNull(UserContextHolder.get());
    }

    @Test
    void rejectsInvalidUserTokenWhenProvided() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", SERVICE_TOKEN);
        request.addHeader("access-token", "Bearer invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtUtil.validateAccessToken("Bearer invalid")).thenReturn(false);

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(any(), any());
        assertEquals(401, response.getStatus());
    }

    @Test
    void establishesAndClearsUserContextForAuthenticatedRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", SERVICE_TOKEN);
        request.addHeader("access-token", "Bearer valid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        UserContextDTO context = UserContextDTO.builder().userId(7).username("alice").build();
        when(jwtUtil.validateAccessToken("Bearer valid")).thenReturn(true);
        when(jwtUtil.parseUserContext("Bearer valid")).thenReturn(context);
        User user = User.builder().id(7).username("alice").userType("SYSTEM_USER").build();
        when(userMapper.selectById(7)).thenReturn(user);
        when(jwtUtil.matchesCurrentUser(context, user)).thenReturn(true);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(UserContextHolder.get());
    }

    @Test
    void configuredUserTokenStillResolvesDatabaseUser() throws Exception {
        mcpUserBindingProperties.getUsers().put("alice", "fixed-token");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", SERVICE_TOKEN);
        request.addHeader("access-token", "fixed-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        User user = User.builder().id(7).username("alice").userType("SYSTEM_USER").build();
        when(userMapper.selectOne(any())).thenReturn(user);
        FilterChain chain = (req, resp) -> {
            assertEquals(7, UserContextHolder.get().getUserId());
            assertEquals("alice", UserContextHolder.get().getUsername());
        };

        filter.doFilter(request, response, chain);

        verify(jwtUtil, never()).validateAccessToken(any());
        assertEquals(200, response.getStatus());
        assertNull(UserContextHolder.get());
    }

    @Test
    void rejectsJwtAfterPasswordChange() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", SERVICE_TOKEN);
        request.addHeader("access-token", "Bearer old");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtUtil.validateAccessToken("Bearer old")).thenReturn(true);
        when(jwtUtil.parseUserContext("Bearer old")).thenReturn(UserContextDTO.builder()
                .userId(7).username("alice").build());
        when(userMapper.selectById(7)).thenReturn(User.builder().id(7).username("alice")
                .userType("SYSTEM_USER").build());

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        verify(chain, never()).doFilter(any(), any());
        assertNull(UserContextHolder.get());
    }

    @Test
    void rejectsInvalidServiceTokenBeforeUserAuthentication() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.setParameter("token", "wrong");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(any(), any());
        verify(jwtUtil, never()).validateAccessToken(any());
        assertEquals(401, response.getStatus());
    }
}
