---
name: foundry-instance-management
description: 精确查询、筛选、统计、创建、修改和删除 Foundry 对象实例及其属性数据。用户提到某对象的数据、记录、实例、主键、属性值或批量造数时使用。
---

# Foundry 实例管理

对象是 schema，实例是数据。先定位对象并读取属性定义，尤其是主键、标题键、数据类型、存储分组和数据源列。

## 高效查询路由

按以下优先级选择最窄的工具：

1. 已知对象和主键：`getEntitiesByIds`；完整详情用 `getEntityDetail` 或 `getEntityPropertyRowDetail`。
2. 按单个可见属性精确筛选：`searchEntities`。
3. 只需分页浏览：`listEntities`，默认每页 10～20 条。
4. 只取指定列并过滤：`queryInstancePropertyData`。
5. 需要聚合、分组、排序或复杂过滤树：`genericQueryEntityProperties`。
6. 动态存储分组继续翻页：`getEntityPropertyRowDetailPage`。

先用 `getPropertyInfoByOntologyId` 校验属性 `apiName` 和类型。过滤条件尽量下推到查询工具，不先拉全量再在对话中筛选。无明确要求不获取全部实例。

## 写入与修改

- 批量创建：`createEntities`。提交前校验每行主键和字段类型；大批量分批处理并报告每批结果。
- 新增动态属性行：`insertEntityProperty`；修改：`updateEntityProperty`；删除实例或属性行：`deleteEntityProperty`。
- 数据写入后需要图关系能力时，使用 `completeEntityNode`；全对象同步节点才使用 `createEntityNodes`。
- `generateEntities` 会先清空已有实例再生成，必须明确告知并二次确认，不能作为普通新增使用。

## 验收与安全

创建或更新后按主键回查。删除前说明删除的是主表实例还是动态属性行；必要时再清理图库节点。不得把显示名称当主键，不得静默转换无法确定的数据类型。

