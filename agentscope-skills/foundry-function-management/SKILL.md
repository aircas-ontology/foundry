---
name: foundry-function-management
description: 查询、创建、测试、发布、执行和维护 Foundry 自定义脚本、外部 API 与容器函数。用户提到函数、算子、脚本、外部接口或容器能力时使用；不创建基础查询或函数编排。
---

# Foundry 函数管理

仅支持 `CUSTOMIZE`、`EXTERNAL`、`CONTAINER`。即使底层工具仍暴露 `BASIC_QUERY` 或 `COMPOSITE`，也不得查询为可创建能力、创建、测试或推荐这两类历史函数。

## 查询路由

- 列表：`pageGetFunctions`，`types` 只传上述三类；默认分页，尽量带 `ontologySpaceId`。
- 详情：`getFunctionDetail`；版本：`getFunctionVersions`。
- 已知 `functionApi` 但未知版本时先查版本，不默认猜最新版。

## 创建流程

1. 确认空间、`functionApi`、`displayName`、版本和类型；检查同空间同名函数与已有版本。
2. `CUSTOMIZE`：确认语言，生成带 `handle` 入口的代码，调用 `parseFunctionParams`，再由用户确认参数。
3. `EXTERNAL`：确认 endpoint、HTTP method、鉴权方式、path/query/header/body 输入位置和输出路径。
4. `CONTAINER`：确认镜像、接口文档、运行命令及选中的接口。
5. 调用 `createFunction` 后必须用 `getFunctionDetail` 回查。
6. 使用 `testFunction` 测试；测试通过且用户明确同意后才调用 `publishFunction`。

## 参数结构约束

允许标量、对象含标量字段、集合含标量、集合含对象且对象只含标量字段。集合含对象表示例：

```json
[
  {
    "paramName": "targets",
    "paramType": "LIST",
    "category": "INPUT",
    "paramOrder": 1,
    "fields": [
      {
        "paramName": "target",
        "paramType": "OBJECT",
        "fields": [
          {"paramName": "id", "paramType": "STRING"},
          {"paramName": "score", "paramType": "DOUBLE"}
        ]
      }
    ]
  }
]
```

禁止对象继续嵌套对象、集合嵌套集合及 `List<List<Object>>`。字段过多或结构更深时先让用户简化；不要利用 DTO 的递归 `fields` 绕过限制。参数类型仅用 `OBJECT/STRING/INTEGER/LONG/FLOAT/DOUBLE/BOOL/BYTE/SHORT/CHAR/LIST/DATE`，分类仅用 `INPUT/OUTPUT`。

## 生命周期与安全

- 修改前取详情；已发布版本不直接覆盖，优先创建更高版本。
- 执行前查看详情并按定义组装参数；异步返回 `taskId` 后用 `getFunctionExecuteResult` 查询。
- 下线、删除前检查行为引用并确认；删除必须同时给出空间、API 和精确版本。
- `functionCallback` 是执行器回调入口，普通对话不得调用。

