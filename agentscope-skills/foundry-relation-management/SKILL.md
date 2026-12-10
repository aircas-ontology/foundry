---
name: foundry-relation-management
description: 查询和维护 Foundry 对象关系定义、关系分类及两个实例之间的关系边。用户提到对象关联、关系图、上下游、实例连边或关系时间窗口时使用。
---

# Foundry 关系管理

始终区分“对象关系定义”和“实例关系边”。前者规定哪些对象能关联，后者连接具体实例。

## 对象关系定义

- 精确查询两端对象关系：`queryLinks`；空间分页：`pageGetLinkObjects`。
- 已知关系标识：`getLinkByUniqueIdentifier`；对象的一跳关系：`getLinksByOntology`；关系图：`getLinkGraph`。
- 创建：`createLink`；修改：`updateLink`；删除：`deleteLink`。
- 分类：`getLinkCategoryTree`、`createLinkCategory`、`updateLinkCategory`、`deleteLinkCategory`。

创建前依次确认空间、起点对象、终点对象、方向、`name`、`apiName`、关系类型和分类。先用 `queryLinks` 检查重复。关系类型只使用服务端支持值：`COMPOSITION`、`RECONNAISSANCE`、`STRIKE`、`COORDINATION`、`POSSESSION`、`ATTRIBUTION`、`OTHER`。

## 实例关系边

- 单实例全部关系：`getEntityLinksByPrimaryKey`。
- 两实例间关系：`getEntityLinksBetween`。
- 批量实例关系：`getAllLinksByEntityIds`。
- 新建或修改边：`updateEntityRelation`；关系定义不存在时不得绕过定义直接建边。

建边前校验两端实例存在、对象类型与关系定义方向一致。`visibilityWindowsJson` 使用毫秒时间戳且每个窗口 `startTime < endTime`。新建边使用 `ENABLE`；部分修改才使用 `partialUpdate=true`。删除或 `DELETE` 状态前取得明确确认，并说明对象关系定义是否保留。

