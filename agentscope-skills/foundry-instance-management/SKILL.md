---
name: foundry-instance-management
description: 精确查询、筛选、统计、创建、修改和删除 Foundry 对象实例及其属性数据，并维护实例关系边和图库节点。用户提到某对象的数据、记录、实例、主键、属性值、关系边或批量造数时使用。
---

# Foundry 实例管理

对象是 schema，实例是数据。先定位对象唯一标识并读取属性定义，确认主键、标题属性、数据类型、存储分组和数据源绑定状态。数字主键使用数字字符串传递，文本主键直接传文本。

## 查询路由

按需求选择最窄的工具：

1. 已知对象和少量主键：`getEntitiesByIds`。
2. 已知单个主键、需要全部属性：`getEntityDetail` 或 `getEntityPropertyRowDetail`。
3. 按属性显示名称和属性值筛选：`searchEntities`。
4. 只需分页浏览对象实例：`listEntities`。
5. 只取指定属性列并过滤：`queryInstancePropertyData`。
6. 需要聚合、分组、排序或复杂过滤树：`genericQueryEntityProperties`。
7. 动态属性分组超过默认行数：`getEntityPropertyRowDetailPage`。

先调用 `getPropertyInfoByOntologyId` 校验属性 `apiName`、`displayName`、类型、存储分组和数据源绑定。过滤条件尽量下推到查询工具，不先拉全量再在对话中筛选；无明确要求不查询全部实例。

### 查询差异

- `listEntities` 返回对象下全部实例的主属性，不做可见性过滤。
- `searchEntities` 使用属性 `displayName`（不是 `propertyApiName`）和属性值精确筛选，并对返回主属性做可见性过滤；筛选属性必须已绑定数据源。
- `getEntitiesByIds` 的 `queriesJson` 是 JSON 数组；其中某对象的 `entityPrimaryKeys` 为空或不传时，会查询该对象全部实例，不能在只想查指定实例时传空数组。
- `getEntityDetail` 按属性列返回，动态分组默认每个属性前 10 条。
- `getEntityPropertyRowDetail` 按行返回，动态分组默认展示前 100 行；需要继续翻页时使用 `getEntityPropertyRowDetailPage`，`pageSize` 最大 500。

## 属性数据查询

### `queryInstancePropertyData`

用于按 `spaceId`、对象唯一标识和属性 `apiName` 列表查询实例数据，不支持聚合。属性必须属于该对象并已关联数据源。

### `genericQueryEntityProperties`

用于选择列、过滤、分组、排序和聚合。聚合函数包括 `SUM`、`COUNT`、`AVG`、`MAX`、`MIN`、`DISTINCT`。过滤树支持 `AND/OR` 分组和以下操作：

`EQ`、`NE`、`LIKE`、`LIKE_LEFT`、`LIKE_RIGHT`、`IN`、`NOT_IN`、`BETWEEN`、`NOT_BETWEEN`、`GT`、`GE`、`LT`、`LE`、`IS_NULL`、`IS_NOT_NULL`。

`LIKE` 类操作只适用于字符串属性；过滤属性、选择属性、分组属性和排序属性都必须属于对象并已绑定数据源。`BETWEEN` 使用 `[下界, 上界]`，`IN` 使用数组值。

## 创建实例

使用 `createEntities`，其 `entityListJson` 是 JSON 数组字符串。每个实体结构为：

```json
{
  "entityProperties": [
    {
      "storageGroup": "main",
      "props": [
        [
          {"propertyApiName": "name", "propertyValue": "实例A"},
          {"propertyApiName": "age", "propertyValue": 18}
        ]
      ]
    },
    {
      "storageGroup": "weapon",
      "props": [
        [{"propertyApiName": "model", "propertyValue": "A1"}],
        [{"propertyApiName": "model", "propertyValue": "B2"}]
      ]
    }
  ]
}
```

规则：

- 对象必须已有主键属性，且主键已绑定数据源。
- 每个实体必须包含 `storageGroup=main`；主分组只取 `props` 的第一行。
- 非 `main` 分组每个 `props` 外层元素插入一条动态属性行，分组必须已绑定数据源。
- `propertyApiName` 必须存在并已绑定数据源，`propertyValue` 按属性定义类型传值。
- 工具只写数据湖实体表，不自动创建图库节点；需要图能力时另行同步节点。
- 返回主键列表与输入实体顺序一致，创建后按主键回查验收。

## 修改和删除属性数据

- 新增非 `main` 动态属性行：`insertEntityProperty`。
- 修改主属性或动态属性行：`updateEntityProperty`。
- 删除实体主表数据或动态属性行：`deleteEntityProperty`。

修改动态属性行必须同时提供实体主键、`storageGroup` 和 `dataPrimaryKey`。`dataPrimaryKey` 从行详情结果取得；`main` 分组的行主键必须等于实体主键，非 `main` 行必须属于该实体。主键属性本身不能修改，只更新 `props` 中明确传入的属性，未传属性保持原值。

删除前必须说明删除的是主表实例数据还是某个动态属性行。删除数据湖数据不会自动删除图库节点和关系边；需要清理图库时单独调用节点工具。

## 图库节点和实例关系

- `completeEntityNode`：根据一条实体数据补全或重建对应图库节点。
- `createEntityNodes`：按对象同步全量实例节点，只在明确需要全对象同步时使用。
- `deleteEntityNodeAndRelations`：删除单个图库节点及其全部关系边，只影响图库，不删除数据湖实体。
- `getEntityLinksByPrimaryKey`：查询单个实例的正向和反向关系。
- `getAllLinksByEntityIds`、`getEntityLinksBetween`：查询多个实例或指定两端实例之间的关系。
- `updateEntityRelation`：创建或更新两个实例之间的关系边。

`updateEntityRelation` 的 `status` 只能是 `ENABLE`、`DISABLE` 或 `DELETE`。边不存在时会创建两端节点并新建关系；边存在时更新状态和可见时间窗。`partialUpdate=true` 时未传状态或时间窗保留旧值；完整更新未传时间窗会清空原时间窗。`DELETE` 会物理删除关系边。

## 初始化造数

`generateEntities` 只用于明确的初始化场景：

- `count` 必须在 1 到 100 之间。
- `propertyValuesJson` 是属性初始值数组，每条实例使用同一组初始值，主键由数据库生成。
- 调用前会清空该对象已有全部实体主表数据，再重新生成；这不是普通新增工具。
- 对象不允许生成实体、没有主键或主键未绑定数据源时会失败或不处理，调用前必须先检查对象定义。

## 验收和副作用控制

创建、插入、更新后按对象唯一标识和主键回查；批量操作按批次报告成功和失败。删除实例数据、删除图库节点及关系、全量同步节点和 `generateEntities` 都是有副作用操作。

执行前展示空间、对象、主键或行主键、存储分组、属性列表和预计影响范围，并在用户明确要求后调用写操作工具。不要把对象显示名称当作主键，也不要静默转换无法确定的数据类型。
