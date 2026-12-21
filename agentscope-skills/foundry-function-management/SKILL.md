---
name: foundry-function-management
description: 查询、创建、测试、发布、执行和维护 Foundry 自定义脚本、外部 API 与容器函数。用户提到函数、算子、脚本、外部接口或容器能力时使用；不创建基础查询或函数编排。
---

# Foundry 函数管理

仅支持 `CUSTOMIZE`、`EXTERNAL`、`CONTAINER`。即使底层工具仍暴露 `BASIC_QUERY` 或 `COMPOSITE`，也不得查询为可创建能力、创建、测试或推荐这两类历史函数。

## 查询路由

- 列表：`pageGetFunctions`，查询可用函数时显式传 `types=CUSTOMIZE,EXTERNAL,CONTAINER`；默认分页，尽量带 `ontologySpaceId`。未传类型时接口可能返回历史的 `BASIC_QUERY` 或 `COMPOSITE`，这两类只做识别或展示，不作为可用能力推荐。
- 详情：`getFunctionDetail`；版本：`getFunctionVersions`。详情返回 `BASIC_QUERY` 或 `COMPOSITE` 时，只允许读取其历史定义，不要据此创建、测试、执行、发布或绑定行为。
- 已知 `functionApi` 但未知版本时先查版本，不默认猜最新版。

## 创建流程

1. 确认空间、`functionApi`、`displayName`、版本和类型；检查同空间同名函数与已有版本。全新创建时 `basedOnOldVersion=false` 或不传，同空间内 `functionApi` 不能重复；基于旧版本创建时传 `basedOnOldVersion=true`，允许复用 `functionApi`，但 `api+version` 不能重复且新版本必须大于当前最大版本。容器函数版本固定为 `1.0.0`。
2. `CUSTOMIZE`：确认语言并生成带 `handle` 入口的代码。先调用 `parseFunctionParams(language, code)`；该工具只解析参数，不保存函数。检查返回的 `status`、`parsed`、`parameters`，核对入参和出参的名称、类型、方向及 `fields`，必要时补齐描述和结构。解析失败或结构缺失时先修正脚本或显式声明参数，不把不完整的解析结果直接保存。
3. 把核对后的 `parameters` 序列化成 JSON 数组字符串，作为 `createFunction.parametersJson`，并同时传入与解析时相同的 `language` 和 `code`。创建与更新的 `parametersJson` 是 `FunctionParamDTO[]` 参数定义，含 `paramName`、`paramType`、`category`、`paramOrder`，以及可选的 `description`、`referenceType`、`fields`、`paramSchema`；`INPUT` 和 `OUTPUT` 都要保存。不要把执行时的参数值放在这里。`parsed=false` 时，如脚本确实无需参数或无法静态解析，先明确完整的手工参数定义再保存；不要依赖保存接口自动解析，非 Groovy 语言不会回退解析。
4. `EXTERNAL`：确认 endpoint、HTTP method、鉴权方式、path/query/header/body 输入位置和输出路径。
5. `CONTAINER`：确认镜像、接口文档、运行命令及选中的接口。
6. 调用 `createFunction` 后用 `getFunctionDetail` 回查参数定义，确认入参、出参和 `fields` 均正确保存。创建接口本身不会替代前面的脚本参数解析流程；非 Groovy 语言不传参数定义时，服务不会自动回退解析。
7. 使用 `testFunction` 测试；测试通过且用户明确同意后才调用 `publishFunction(spaceId, functionApi, version)`，随后用 `getFunctionDetail` 核对 `publishStatus=1`。

## 参数结构约束

入参使用标量、结构明确的对象，或带明确元素类型的集合。不要把 `Map` 或无明确字段的 `Object` 当作入参结构：脚本解析器无法稳定推导它们的字段和嵌套层级。优先采用扁平参数或最多两层结构；入参最多三层。层级从顶层参数算第 1 层，每进入一级 `fields` 加 1 层。集合中的对象及其字段也按展开后的 `fields` 层级计数。

创建参数定义的两层示例：

```json
[
  {
    "paramName": "request",
    "paramType": "OBJECT",
    "category": "INPUT",
    "paramOrder": 1,
    "fields": [
      {"paramName": "userId", "paramType": "STRING"},
      {"paramName": "score", "paramType": "DOUBLE"}
    ]
  }
]
```

集合参数保留解析器返回的元素类型文本，例如 `List<Target>`，不要擅自改成裸 `LIST`；对象字段以解析结果的 `fields` 为准。`parseFunctionParams` 返回的 `parameters` 可作为保存请求的基础，但 `elementType` 只是解析结果的展示辅助字段，保存接口会忽略它；保存前应人工补充或确认 `description`、`paramSchema` 和未展开完整的 `fields`。出参保存模型允许继续嵌套，业务上不限制层级；Java/Groovy 以及工程类反射自动展开目前有 `MAX_FIELD_DEPTH = 4` 的保护，更深的出参必须手工补齐 `fields`，不能假定解析结果完整。`Map` 或动态 `Object` 出参也不能依赖自动解析得到完整结构。参数分类仅用 `INPUT/OUTPUT`。

Groovy 对 `Map` 入参可能通过脚本体中的 `input.get("字段名")` 推断出若干字段，但这是启发式结果，只能作为提示，不能替代明确的对象字段定义。入参仍应优先使用有字段声明的对象，或带明确元素类型的集合。

执行或测试函数时，`parametersJson` 改为 `FunctionParameter[]` 实参列表：传 `paramName`、`paramType`、`paramValue`，或用 `fields` 逐层赋值；不要传创建时的 `category`、`paramOrder` 或 `OUTPUT` 定义。显式 `paramValue:null` 表示传入空值，省略 `paramValue` 表示未赋值；`paramValue` 与 `fields` 同时出现时优先采用 `paramValue`。

## 外部 API 与容器函数

- `EXTERNAL` 的 `apiConfig` 中，`inputs[].name` 是 HTTP 请求键名，`location` 支持 `path`、`query`、`header`、`body`，缺省为 `body`；`outputs[].name` 是响应 JSON 的取值路径，例如 `data.order.amount`。创建或更新时服务会按 `inputs/outputs` 生成 `INPUT/OUTPUT` 函数参数及其 `fields`。
- `CONTAINER` 的 `containerConfig` 必须提供镜像、接口文档、完整 `docker run` 命令和非空 `selectedInterfaces`。一次创建会按选中的接口生成多条接口函数，并创建一个容器运行实例；容器函数不支持更新，修改镜像或接口时删除后重新创建。

## 测试、修改与执行

- `testFunction` 有两种模式：已保存函数传 `functionApi`、`version`、`ontologySpaceId`；尚未保存的脚本或外部 API 草稿不传 `functionApi`，传 `type=CUSTOMIZE/EXTERNAL` 及相应的 `code`、`language` 或 `apiConfigJson`。两种模式的 `parametersJson` 都是 `FunctionParameter[]` 实参，不是创建参数定义。测试结果要检查实际返回值和错误，不能仅凭工具调用成功就判断业务正确。
- 修改用 `updateFunction(functionApi, version, ontologySpaceId, ...)`。先用 `getFunctionDetail` 读取精确版本；只能原地修改未发布版本，更新不会改变版本号。需要新版本时使用 `createFunction` 并设置 `basedOnOldVersion=true`。函数 API、类型、语言和名称不能通过更新修改。
- 更新 `CUSTOMIZE` 时，先对修改后的源码调用 `parseFunctionParams` 并核对入参、出参，再把 `FunctionParamDTO[]` 定义作为 `parametersJson` 传给 `updateFunction`。即使只修改描述或参数，也须从详情取当前源码并传回 `code`；服务端会重新校验源码。更新 `EXTERNAL` 时，`apiConfigJson` 不传会沿用已存接口配置；修改接口配置后回查生成的参数定义。修改 `rateLimitTemplateId` 会同步影响同一 API 的全部版本。
- 更新前检查同空间内是否有行为引用该函数 API；只要有引用，服务端就拒绝原地更新。更新后回查详情并重新测试。
- 正式执行用 `executeFunction(functionApi, version, ontologySpaceId, parametersJson)`；先查详情确认精确版本已发布，再按 `INPUT` 定义组装 `FunctionParameter[]` 实参。返回值是保留 `data` 等字段的 JSON 字符串；若返回 `taskId`，用 `getFunctionExecuteResult(taskId)` 查询 `PENDING`、`COMPLETED` 或 `FAILED` 及最终结果。

## 下线、删除与安全

- 下线用 `unpublishFunction(spaceId, functionApi, version)`，删除用 `deleteFunction(spaceId, functionApi, version)`。两个工具都必须指定空间、API 和精确版本；已发布版本必须先下线才能删除。服务端按同空间的函数 API 检查行为引用，任一版本被相关行为引用时，更新、下线和删除都会被拒绝；先处理行为引用，再执行函数操作。
- 下线和删除前核对目标版本及影响范围；下线后用 `getFunctionDetail` 核对 `publishStatus=0`，删除后用 `getFunctionVersions` 确认该版本已移除。`functionCallback` 是执行器回调入口，普通对话不得调用。

