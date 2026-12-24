# Foundry MCP 用户配置

内嵌 AgentScope 时，每个用户在自己的 MCP 面板添加一条 `foundry` 配置。服务端按
`headers.access-token` 里的固定口令反查用户名（见 ontology-server `application.yml`
的 `ontology.mcp-user-binding.users`），再从数据库 `user_space_role` 读取角色绑定和空间权限；调整绑定后无需修改 MCP 配置。

## 使用方式

1. 以该用户身份进入页面：`http://<host>:18080/chat/?user=<用户名>`，或控制台执行
   `localStorage.setItem('username','<用户名>'); location.reload();`
2. MCP 面板 →「从配置」→ 粘贴下面对应用户的 JSON。
3. 同名配置重复添加会 409 且不覆盖；换口令时先删除再添加。
4. MCP 属于「agent + 会话」，新建会话后从库添加一次即可。

地址说明：默认用部署地址 `http://172.16.18.181:37002/ontology/mcp`；
本地调试换成 `http://127.0.0.1:37002/ontology/mcp`（AgentScope 在 docker 里时用
`host.docker.internal`）。`timeout` 省略则默认 30 秒，大结果查询建议保留 60。

## 口令与空间

| 用户 | access-token |
|---|---|
| hg | foundry-mcp-hg-7k3q9x |
| admin | foundry-mcp-admin-9r5t2w |
| zzly | foundry-mcp-zzly-0a90e3 |
| xlglly | foundry-mcp-xlglly-c87e08 |
| bdgzly | foundry-mcp-bdgzly-a6a333 |
| zzgzly | foundry-mcp-zzgzly-088de1 |
| zbgl | foundry-mcp-zbgl-b15edb |
| zzmbly | foundry-mcp-zzmbly-c2ed82 |
| zcqbly | foundry-mcp-zcqbly-8870d1 |
| jdbzly | foundry-mcp-jdbzly-05b3e6 |
| missile | foundry-mcp-missile-849149 |
| jymmly | foundry-mcp-jymmly-2107a7 |
| xxtxly | foundry-mcp-xxtxly-988457 |
| gcbzly | foundry-mcp-gcbzly-ae99d6 |
| haqly | foundry-mcp-haqly-8cd298 |
| hqbzly | foundry-mcp-hqbzly-2f8bd7 |
| zdgly | foundry-mcp-zdgly-5a0ee8 |
| gfdly | foundry-mcp-gfdly-e51967 |
| ghbzly | foundry-mcp-ghbzly-54a11b |
| zhfk | foundry-mcp-zhfk-9b64df |

> MCP 固定口令只用于识别数据库用户；空间范围由 `user_space_role` 实时确定。
> 未绑定空间角色的普通用户看不到任何空间，平台管理员角色可访问全部空间。

## 各用户配置

### hg

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-hg-7k3q9x"},"timeout":60}}}
```

### admin

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-admin-9r5t2w"},"timeout":60}}}
```

### zzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zzly-0a90e3"},"timeout":60}}}
```

### xlglly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-xlglly-c87e08"},"timeout":60}}}
```

### bdgzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-bdgzly-a6a333"},"timeout":60}}}
```

### zzgzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zzgzly-088de1"},"timeout":60}}}
```

### zbgl

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zbgl-b15edb"},"timeout":60}}}
```

### zzmbly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zzmbly-c2ed82"},"timeout":60}}}
```

### zcqbly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zcqbly-8870d1"},"timeout":60}}}
```

### jdbzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-jdbzly-05b3e6"},"timeout":60}}}
```

### missile

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-missile-849149"},"timeout":60}}}
```

### jymmly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-jymmly-2107a7"},"timeout":60}}}
```

### xxtxly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-xxtxly-988457"},"timeout":60}}}
```

### gcbzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-gcbzly-ae99d6"},"timeout":60}}}
```

### haqly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-haqly-8cd298"},"timeout":60}}}
```

### hqbzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-hqbzly-2f8bd7"},"timeout":60}}}
```

### zdgly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zdgly-5a0ee8"},"timeout":60}}}
```

### gfdly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-gfdly-e51967"},"timeout":60}}}
```

### ghbzly

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-ghbzly-54a11b"},"timeout":60}}}
```

### zhfk

```json
{"mcpServers":{"foundry":{"url":"http://172.16.18.181:37002/ontology/mcp","headers":{"token":"foundry-mcp-internal-token-2026","access-token":"foundry-mcp-zhfk-9b64df"},"timeout":60}}}
```
