package com.aircas.ptr.foundry.ontology.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * AgentScope 内嵌场景下 MCP 用户口令的绑定配置。
 * <p>
 * key 为用户名（users.username），value 为写死在 AgentScope MCP 配置里的固定口令；
 * 服务端收到请求头中的口令后反查用户，用户可见空间按 user_space_role 权限模型确定。
 * 口令只是固定字符串，不是 JWT，不存在过期语义；未登记的口令仍按登录 JWT 校验。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ontology.mcp-user-binding")
public class McpUserBindingProperties {

    /**
     * 用户名（users.username，大小写敏感） → 固定口令
     */
    private Map<String, String> users = new HashMap<>();

    /**
     * 按固定口令反查用户名，未登记的口令返回 null。
     */
    public String resolveUsername(String token) {
        if (StringUtils.isBlank(token) || users == null || users.isEmpty()) {
            return null;
        }
        String value = token.trim();
        for (Map.Entry<String, String> entry : users.entrySet()) {
            if (StringUtils.equals(StringUtils.trim(entry.getValue()), value)) {
                return entry.getKey();
            }
        }
        return null;
    }
}
