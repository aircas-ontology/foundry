# Foundry AgentScope Skills

| Skill | 用途 |
|---|---|
| `foundry-space-governance` | 空间、分组、对象分类治理 |
| `foundry-object-modeling` | 对象定义的查询、创建、修改和删除 |
| `foundry-property-modeling` | 属性、属性分类、可见性和元数据 schema |
| `foundry-instance-management` | 实例精确查询、统计、创建、修改和删除 |
| `foundry-relation-management` | 对象关系定义和实例关系边 |
| `foundry-function-management` | 自定义脚本、外部 API、容器函数全生命周期 |
| `foundry-action-management` | 行为、规则树、执行和调度 |
| `foundry-datasource-modeling` | 数据源、表结构扫描和自动建模 |
| `foundry-import-export` | 空间与对象的备份、迁移和批量导入 |
| `foundry-smart-search` | 跨领域的快速、准确查询路由 |

函数 Skill 明确排除历史类型 `BASIC_QUERY` 和 `COMPOSITE`。每个子目录均是可独立上传的标准 Skill；若平台要求 ZIP，使用 `packages/` 下的同名压缩包。

各用户的 MCP 接入配置（`foundry` 服务地址、服务令牌、每人 access-token）见 `MCP_CONFIGS.md`。
本体助手 Agent 的系统提示词（中文思考/回答约束）见 `AGENT_SYSTEM_PROMPT.md`。
