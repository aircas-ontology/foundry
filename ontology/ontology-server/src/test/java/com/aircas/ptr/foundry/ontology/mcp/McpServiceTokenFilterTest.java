package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.config.McpUserBindingProperties;
import com.aircas.ptr.foundry.ontology.config.SpaceBindingProperties;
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
    private final SpaceBindingProperties spaceBindingProperties = mock(SpaceBindingProperties.class);
    private final McpUserBindingProperties mcpUserBindingProperties = new McpUserBindingProperties();
    private final McpServiceTokenFilter filter = new McpServiceTokenFilter(
            SERVICE_TOKEN, jwtUtil, userMapper, spaceBindingProperties,
            mcpUserBindingProperties);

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
        when(userMapper.selectOne(any())).thenReturn(User.builder().id(7).username("alice").build());
        when(spaceBindingProperties.resolveSpaceId("alice")).thenReturn(12);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertEquals(12, context.getSpaceId());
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
