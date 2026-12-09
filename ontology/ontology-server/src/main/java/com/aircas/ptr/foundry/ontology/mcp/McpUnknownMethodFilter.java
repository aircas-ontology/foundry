package com.aircas.ptr.foundry.ontology.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * MCP 未知方法兜底过滤器。
 *
 * <p>MCP Java SDK（{@code mcp-core} / {@code mcp-spring-webmvc} 2.0.0）对未注册的方法先在
 * {@code DefaultMcpStatelessServerHandler} 里抛 {@code McpError(-32601)}，该异常绕过了 handler 自己的
 * {@code onErrorResume}，被 {@code WebMvcStatelessServerTransport.handlePost} 当作普通异常吞成
 * <b>HTTP 500 + {@code -32603}</b>。而 2026-07-28 起的客户端在 {@code server/discover} 版本协商探查中把
 * probe 收到的 5xx 判为<b>协商硬失败</b>（{@code EraNegotiationFailed}），不会回退到 2025 的 {@code initialize}
 * 握手，于是根本连不上。</p>
 *
 * <p>本过滤器在进入 SDK 之前拦下这类请求：方法名不在 2025-era（本服务端可能注册的）方法集合内、且是带 {@code id}
 * 的 JSON-RPC 请求（通知没有 {@code id}，一律放行由 SDK 回 202）时，直接返回 <b>404 + {@code -32601 Method
 * not found}</b>。客户端把非 5xx 的 JSON-RPC 错误读作「该服务端不支持此方法」，从而回退旧协议正常连接。</p>
 *
 * <p>方法集合取自 SDK 的 {@code McpSchema.METHOD_*} 常量，是 2025-era 的封闭集合（旧规范不会再新增方法名），
 * 因此不存在「SDK 升级后新增合法方法被误拦」的漂移；新-era 方法名一律落在集合外被兜底。放行的报文用
 * {@link CachedBodyRequest} 回放，SDK 仍能正常读取请求体。</p>
 */
public class McpUnknownMethodFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(McpUnknownMethodFilter.class);

    /** 超过该长度的报文不缓冲、不判定（{@code tools/call} 的入参可能很大，只为探查报文承担内存开销）。 */
    private static final long MAX_INSPECT_BODY_BYTES = 1L << 20;

    /** 2025-era 协议下客户端可能发给服务端、且 SDK 有机会注册 handler 的方法名。 */
    private static final Set<String> KNOWN_METHODS = Set.of(
            McpSchema.METHOD_INITIALIZE,
            McpSchema.METHOD_PING,
            McpSchema.METHOD_TOOLS_LIST,
            McpSchema.METHOD_TOOLS_CALL,
            McpSchema.METHOD_RESOURCES_LIST,
            McpSchema.METHOD_RESOURCES_READ,
            McpSchema.METHOD_RESOURCES_TEMPLATES_LIST,
            McpSchema.METHOD_RESOURCES_SUBSCRIBE,
            McpSchema.METHOD_RESOURCES_UNSUBSCRIBE,
            McpSchema.METHOD_PROMPT_LIST,
            McpSchema.METHOD_PROMPT_GET,
            McpSchema.METHOD_COMPLETION_COMPLETE,
            McpSchema.METHOD_LOGGING_SET_LEVEL,
            McpSchema.METHOD_ROOTS_LIST,
            McpSchema.METHOD_SAMPLING_CREATE_MESSAGE,
            McpSchema.METHOD_ELICITATION_CREATE);

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        if (!"POST".equalsIgnoreCase(req.getMethod()) || req.getContentLengthLong() > MAX_INSPECT_BODY_BYTES) {
            chain.doFilter(request, response);
            return;
        }

        byte[] body = req.getInputStream().readAllBytes();
        JsonNode message = parse(body);
        JsonNode methodNode = message == null ? null : message.get("method");
        JsonNode idNode = message == null ? null : message.get("id");
        if (methodNode != null && methodNode.isTextual() && idNode != null && !idNode.isNull()
                && !KNOWN_METHODS.contains(methodNode.asText())) {
            log.warn("MCP 方法 {} 本服务端不支持，按 -32601 返回以触发客户端旧协议回退", methodNode.asText());
            writeMethodNotFound((HttpServletResponse) response, methodNode.asText(), idNode);
            return;
        }
        chain.doFilter(new CachedBodyRequest(req, body), response);
    }

    /** 解析成树；非法 JSON 一律返回 {@code null} 交给 SDK 自行回 400，本过滤器不越权判定。 */
    private JsonNode parse(byte[] body) {
        if (body.length == 0) {
            return null;
        }
        try {
            return objectMapper.readTree(body);
        } catch (IOException e) {
            return null;
        }
    }

    private void writeMethodNotFound(HttpServletResponse response, String method, JsonNode id) throws IOException {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("jsonrpc", "2.0");
        payload.set("id", id.deepCopy());
        ObjectNode error = payload.putObject("error");
        error.put("code", McpSchema.ErrorCodes.METHOD_NOT_FOUND);
        error.put("message", "Method not found: " + method);

        response.setStatus(HttpStatus.NOT_FOUND.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(payload));
        response.getWriter().flush();
    }

    /** 请求体已被本过滤器读走的回放包装：{@code getInputStream}/{@code getReader} 重新吐出一份。 */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    // 同步读取，不使用异步读
                }

                @Override
                public int read() {
                    return in.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
