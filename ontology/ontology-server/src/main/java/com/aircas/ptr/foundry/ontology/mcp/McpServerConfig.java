package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.config.McpUserBindingProperties;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserMapper;
import com.aircas.ptr.foundry.ontology.utils.JwtUtil;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ClassUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP Server 配置。
 *
 * <p>通过 {@link McpTools} 标记接口自动收集容器内所有工具 Bean（{@code OntologyMetaMcpTools}、
 * {@code OntologyGroupMcpTools}、{@code OntologyCategoryMcpTools}、{@code DatasourceMcpTools} 等），
 * 交给 {@link MethodToolCallbackProvider} 反射扫描其 {@code @Tool} 方法，构成 {@link ToolCallbackProvider}；
 * Spring AI MCP Server 自动配置据此生成 {@code tools/list} 能力清单，供 agent-server 启动时动态发现。
 * 传输协议由 {@code spring.ai.mcp.server.protocol} 决定：{@code STREAMABLE}（现行，单端点 {@code /mcp}，
 * 支持流式响应）或 {@code SSE}（旧 HTTP+SSE，{@code /sse} 建连 + {@code /mcp/message} 收发）。本项目用 STREAMABLE。</p>
 *
 * <p>扩展约定：新增工具类只需 {@code implements McpTools} 并加 {@code @Component}，无需修改本配置。</p>
 *
 * <p>同时注册 {@link McpServiceTokenFilter}，仅对 {@code /sse} 建连做服务令牌校验（服务级信任）。
 * 过滤器不声明为 {@code @Component}，改由本 {@link FilterRegistrationBean} 精确绑定 URL，避免被
 * Spring Boot 自动注册到 {@code /*} 造成重复拦截。</p>
 *
 * <p>另注册 {@link McpUnknownMethodFilter}：SDK 会把未知方法（如新协议的 {@code server/discover} 探查）回成
 * HTTP 500，导致新版客户端版本协商直接失败而非回退旧协议，故在进入 SDK 前兜底为 404 + {@code -32601}。</p>
 */
@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider mcpToolCallbackProvider(List<McpTools> mcpTools) {
        List<ToolCallback> callbacks = new ArrayList<>();
        for (McpTools group : mcpTools) {
            String className = ClassUtils.getUserClass(group).getSimpleName();
            String category = categoryOf(className);
            ToolCallback[] original = MethodToolCallbackProvider.builder()
                    .toolObjects(group)
                    .build()
                    .getToolCallbacks();
            for (ToolCallback callback : original) {
                callbacks.add(new CategorizedToolCallback(callback,
                        categoryOf(className, callback.getToolDefinition().name(), category)));
            }
        }
        return ToolCallbackProvider.from(callbacks);
    }

    /** 分类只写入 tools/list 的描述；工具名、参数结构和调用行为保持兼容。 */
    static String categoryOf(String className) {
        return switch (className) {
            case "OntologySpaceMcpTools" -> "空间";
            case "OntologyMetaMcpTools", "OntologyGroupMcpTools", "OntologyCategoryMcpTools",
                    "OntologyCategoryInitMcpTools", "AgentOntologyBuildMcpTools" -> "对象";
            case "OntologyPropertyMcpTools" -> "属性";
            case "OntologyLinkMcpTools", "OntologyLinkCategoryMcpTools" -> "关系";
            case "OntologyEntityMcpTools", "OntologyInstanceUrlMcpTools" -> "实例";
            case "OntologyFunctionMcpTools", "ContainerRuntimeMcpTools" -> "函数";
            case "OntologyActionMcpTools", "ActionCategoryMcpTools", "ActionSchedulingMcpTools" -> "行为";
            case "DatasourceMcpTools" -> "数据源";
            case "GlobalSearchMcpTools", "VectorSearchMcpTools", "OverviewMcpTools" -> "检索";
            case "UserMcpTools" -> "用户";
            default -> "其他";
        };
    }

    static String categoryOf(String className, String toolName, String defaultCategory) {
        if ("OntologyEntityMcpTools".equals(className)) {
            return switch (toolName) {
                case "getEntityLinksByPrimaryKey", "getAllLinksByEntityIds",
                        "getEntityLinksBetween", "updateEntityRelation",
                        "deleteEntityNodeAndRelations" -> "关系";
                case "executeEntityAction" -> "行为";
                default -> defaultCategory;
            };
        }
        return defaultCategory;
    }

    private record CategorizedToolCallback(ToolCallback delegate, String category) implements ToolCallback {
        @Override
        public ToolDefinition getToolDefinition() {
            ToolDefinition original = delegate.getToolDefinition();
            return ToolDefinition.builder()
                    .name(original.name())
                    .description("【" + category + "】" + original.description())
                    .inputSchema(original.inputSchema())
                    .build();
        }

        @Override
        public ToolMetadata getToolMetadata() {
            return delegate.getToolMetadata();
        }

        @Override
        public String call(String input) {
            return delegate.call(input);
        }

        @Override
        public String call(String input, ToolContext context) {
            return delegate.call(input, context);
        }
    }

    @Bean
    public FilterRegistrationBean<McpServiceTokenFilter> mcpServiceTokenFilterRegistration(
            @Value("${mcp.service-token:}") String serviceToken,
            JwtUtil jwtUtil,
            UserMapper userMapper,
            McpUserBindingProperties mcpUserBindingProperties) {
        FilterRegistrationBean<McpServiceTokenFilter> registration =
                new FilterRegistrationBean<>(new McpServiceTokenFilter(
                        serviceToken, jwtUtil, userMapper, mcpUserBindingProperties));
        // HTTP+SSE 传输建连端点是 /sse；Streamable HTTP 传输单端点是 /mcp。两者都拦，随 protocol 配置切换都生效。
        registration.addUrlPatterns("/sse", "/mcp/message", "/mcp");
        registration.setName("mcpServiceTokenFilter");
        registration.setOrder(1);
        return registration;
    }

    /**
     * 未知方法兜底，排在令牌校验之后：未过鉴权的调用方不应探到服务端协议能力。
     * 端点随 {@code spring.ai.mcp.server.streamable-http.mcp-endpoint} 变化（默认 {@code /mcp}，
     * STATELESS 与 STREAMABLE 传输共用该配置）。
     */
    @Bean
    public FilterRegistrationBean<McpUnknownMethodFilter> mcpUnknownMethodFilterRegistration(
            @Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:/mcp}") String mcpEndpoint) {
        FilterRegistrationBean<McpUnknownMethodFilter> registration =
                new FilterRegistrationBean<>(new McpUnknownMethodFilter());
        registration.addUrlPatterns(mcpEndpoint);
        registration.setName("mcpUnknownMethodFilter");
        registration.setOrder(2);
        return registration;
    }
}
