package com.aircas.ptr.foundry.ontology.mcp;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpServerConfigCategoryTest {

    @Test
    void categorizationKeepsExistingToolNameAndInputSchema() {
        EchoMcpTools group = new EchoMcpTools();
        var original = MethodToolCallbackProvider.builder().toolObjects(group).build().getToolCallbacks()[0];
        var categorized = new McpServerConfig().mcpToolCallbackProvider(List.of(group)).getToolCallbacks()[0];

        assertEquals(original.getToolDefinition().name(), categorized.getToolDefinition().name());
        assertEquals(original.getToolDefinition().inputSchema(), categorized.getToolDefinition().inputSchema());
        assertTrue(categorized.getToolDefinition().description().startsWith("【其他】"));
        assertEquals(original.call("{\"value\":\"hello\"}"), categorized.call("{\"value\":\"hello\"}"));
    }

    @Test
    void classifiesBusinessToolsForModelDiscovery() {
        assertEquals("行为", McpServerConfig.categoryOf("OntologyActionMcpTools"));
        assertEquals("对象", McpServerConfig.categoryOf("OntologyMetaMcpTools"));
        assertEquals("属性", McpServerConfig.categoryOf("OntologyPropertyMcpTools"));
        assertEquals("关系", McpServerConfig.categoryOf("OntologyLinkMcpTools"));
        assertEquals("实例", McpServerConfig.categoryOf("OntologyEntityMcpTools"));
        assertEquals("函数", McpServerConfig.categoryOf("OntologyFunctionMcpTools"));
        assertEquals("空间", McpServerConfig.categoryOf("OntologySpaceMcpTools"));
        assertEquals("关系", McpServerConfig.categoryOf(
                "OntologyEntityMcpTools", "getEntityLinksBetween", "实例"));
        assertEquals("行为", McpServerConfig.categoryOf(
                "OntologyEntityMcpTools", "executeEntityAction", "实例"));
    }

    public static class EchoMcpTools implements McpTools {
        @Tool(name = "echo", description = "回显内容")
        public String echo(@ToolParam(description = "内容") String value) {
            return value;
        }
    }
}
