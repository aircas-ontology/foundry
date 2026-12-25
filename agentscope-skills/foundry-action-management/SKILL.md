---
name: foundry-action-management
description: 查询、创建、修改、测试、发布、执行和调度 Foundry 行为，并维护行为与函数、对象属性、对象关系之间的映射。用户提到行为、动作、实例操作、行为树、行为分类或定时调度时使用。
---

# Foundry 行为管理

行为是挂载到对象或实例上的业务动作，函数是行为调用的算子。行为可以直接操作属性、关系或基础函数，也可以绑定函数，不能把行为定义和函数定义混为一体。

## 行为类型

- `BASE`：基础行为。
  - `PROPERTY_VALUE`：属性值的 `CREATE`、`UPDATE`、`DELETE`。
  - `LINK`：实例关系的 `CREATE`、`UPDATE`、`DELETE`。
  - `BASIC_FUNCTION`：基础函数行为。
  - `BASIC_OPERATOR`：历史类型，只允许读取和执行存量行为，不允许新建或编辑。
- `APPLICATION`：应用行为，绑定一个 `CUSTOMIZE`、`EXTERNAL` 或 `CONTAINER` 函数；发布行为前，绑定的函数必须已发布。
- `TREE`：行为树，编排多个普通行为；行为树本身不绑定函数、对象、关系或参数映射。

`BASIC_QUERY`、`COMPOSITE` 和 `BASIC_OPERATOR` 不作为新建行为时的推荐能力。查询到存量数据时保留其原类型，不能据此创建新的行为。

## 工具路由

### 行为

- 已知空间和行为名称，查询已发布的普通行为：`queryActions`。
- 按空间、对象、分类、状态或类型分页查询：`pageGetActionByOntologyId`。
- 查询完整定义：`getActionByApi`。
- 创建和整体更新：`createAction`、`updateAction`。
- 发布和下线：`publishAction`、`unpublishAction`。
- 删除：`deleteActionByApi`。
- 单实例执行：`executeEntityAction`。
- 按对象全部实例执行：`executeAction`。
- 行为测试：`testAction`。

`queryActions` 只返回已发布且不是行为树的行为；需要查看草稿或行为树时使用分页查询。

### 行为树

- 查询定义：`getTreeDefs`。
- 单实例正式执行：`executeTree`。
- 单实例测试：`testTree`。
- 按对象全部实例执行：`executeTreeBatch`。

### 行为分类

- 扁平列表：`listActionCategories`。
- 创建、修改、删除分类：`createActionCategory`、`updateActionCategory`、`deleteActionCategory`。
- 查询分类树：`getActionCategoryTree`。

一个空间只有一棵行为分类树。`parentId=0` 只能在该空间还没有分类时创建根节点；分类或其子分类下仍有行为时不能删除。

### 调度

- 创建、修改、查询、启动、停止、删除：`createScheduling`、`updateScheduling`、`listScheduling`、`getSchedulingDetailById`、`startScheduling`、`stopScheduling`、`deleteScheduling`。
- 查询执行记录：`getSchedulingResult`。

调度类型只有 `TASK` 和 `RULE`。`MANUAL` 仅用于查询手动执行、行为测试和行为树执行产生的记录，不能创建调度。

## 创建和修改流程

1. 定位空间，查询行为分类并取得同一空间下的 `categoryId`。
2. 查询目标对象、函数和函数版本，确认函数已存在且参数定义完整。
3. 根据行为类型构造 `ActionCreateOrUpdateParam` 的 JSON 字符串，传给 `createAction`。
4. 创建成功后行为是草稿状态；先用 `getActionByApi` 回查完整定义。
5. 用代表性实例调用测试工具，确认结果和写回位置。
6. 用户确认后调用 `publishAction`。

`createAction` 和 `updateAction` 的 MCP 入参都是 JSON 字符串 `actionJson`。`updateAction` 是整体覆盖更新，未传的可选字段可能被清空，必须先取详情，在详情基础上修改后再提交。已被调度绑定的行为，编辑前必须先停止相关调度。

### `BASE` 创建规则

- `PROPERTY_VALUE` 必须指定对象、属性、存储分组和操作。
- `LINK` 必须指定对象、关系定义和操作，并提供关系映射。
- `BASIC_FUNCTION` 使用 `basicFunction` 配置，不传 `functionApi`、`mappingIns` 或 `linkMapping`。
- `BASIC_OPERATOR` 已停止创建和编辑；遇到存量行为只能查询或执行。
- 基础行为可以先保存空壳草稿，但补齐对象、属性、关系或基础函数配置后才能发布。

### `APPLICATION` 创建规则

- 只允许绑定 `CUSTOMIZE`、`EXTERNAL`、`CONTAINER` 函数。草稿可绑定未发布函数，发布行为前必须先发布函数。
- 可以先创建不绑定函数的空壳草稿；未绑定函数时不能配置参数映射或关系映射，也不能发布。
- 应用行为不传 `subjectType`、`operation`、`storageGroup`。
- `ontologyIdentifier` 可以省略；跨对象映射时在每条映射中指定对象。

### `TREE` 创建规则

- 必须传 `ontologySpaceId`、`categoryId` 和 `treeDefinition`。
- 不传对象、函数、基础行为类型、操作、存储分组、关系映射或参数映射。
- 必须且只能有一个根节点，不能嵌套行为树。
- 节点只能绑定本空间的普通行为，且发布行为树前节点行为必须已发布。

## 函数参数和属性映射

应用行为的 `mappingIns` 每行至少要能定位函数参数和数据来源：

- `functionParamId`：函数参数 ID，绑定函数时必填。
- `functionParamExpression`：函数参数表达式。
- `sourceType`：`PROPERTY`、`OBJECT`、`LIST`、`FIXED`、`EXTERNAL`。
- `sourceConfig`：来源配置。
- `ontologyUniqueIdentifier`、`propertyUniqueIdentifier`：对象和属性标识。
- `paramPath`：对象或列表子字段路径，例如 `position.longitude`。
- `rowLimit`：List 入参读取行数，只对 List 入参的对象属性来源有效。
- `groupIndex`：多组输入或输出的分组编号。

不要仅按名称相似自动绑定。必须同时校验函数参数 ID、对象、属性、字段路径和类型。List 入参的多个属性来源必须来自同一对象和同一存储分组，否则行号无法对齐。

出参映射使用：

- `RESULT_ONLY`：只返回函数结果。
- `WRITE_PROPERTY`：把结果写回对象属性。

应用行为的出参可以写回属性，也可以绑定关系。关系映射字段包括 `ontologyLinkUniqIdentifier`、`targetStatus`（`ENABLE`/`DISABLE`）和 `visibilityWindows`。

关系行为的规则：

- `CREATE`：创建关系边，可设置时间窗口。
- `UPDATE`：修改关系状态或时间窗口。
- `DELETE`：物理删除关系边，不使用状态和时间窗口。

## 测试和执行

`testAction`、`testTree` 都是真实执行并写入数据库，不是 dry-run。草稿行为和草稿树也可以测试，调用前必须告知用户可能修改属性、关系或其他业务数据。

- `executeEntityAction`：单个实例执行，可通过 `dataPrimaryKey` 定位分组表行，通过 `entityPrimaryKeys`、`inputParams`、`outputParams` 指定跨对象读写位置。
- `executeAction`：按对象类型遍历全部实例执行，行为必须已发布；支持 `shardIndex` 和 `shardTotal` 分片。`entityPrimaryKey` 只对 `BASIC_FUNCTION` 行为有效。
- `executeTree`：单实例执行已发布行为树。
- `executeTreeBatch`：遍历对象全部实例执行行为树，单个实例失败不应中断整批。

测试或执行前必须确认空间、行为 API、函数版本、对象或实例范围、输入值、出参写回位置和副作用。多组测试要显式设置 `inputMode`：`CARTESIAN`、`GROUP` 或 `OBJECT`；List 入参的一维数组表示列表元素，二维数组才表示候选组。

## 发布、下线和删除

- 应用行为必须绑定函数，且函数已经发布。
- 基础行为必须有有效的对象、属性、关系或基础函数配置。
- 行为树发布前会重新校验整棵树及节点行为。
- 被行为树引用的行为不能下线或删除，必须先处理引用关系。
- 已发布行为不能直接删除，必须先下线。
- 存在行为调度时不能编辑或删除行为，必须先停止或删除调度。
- 删除行为不可恢复。

## 调度规则

- 只有绑定函数的应用行为适合创建调度；属性值、实例关系和没有函数的基础函数行为不能调度。
- 新建调度默认是 `STOP`，创建后不要擅自启动。
- `TASK` 启动后按 cron 真实执行；`RULE` 启动后会立即异步评估存量数据，后续由 CDC 触发。
- 启动调度前必须告知用户会真实写库；停止只影响后续触发，不回滚已经写入的数据。
- 修改调度前必须先停止。删除调度不会删除行为，也不会清理历史执行记录。
- `getSchedulingResult` 查询时，`TASK`/`RULE` 的 `id` 是调度 ID，`MANUAL` 的 `id` 是行为 ID。

删除行为、下线行为、行为树批量执行、调度启动和停止都属于有副作用操作。执行前展示行为 API、对象或实例范围、函数版本、输入参数和计划动作，并在用户明确要求后调用写操作工具。
