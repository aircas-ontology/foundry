---
name: foundry-relation-management
description: 查询和维护 Foundry 对象关系定义、关系分类及两个实例之间的关系边。用户提到对象关联、关系图、上下游、实例连边或关系时间窗口时使用。
---

# Foundry 关系管理

始终区分“对象关系定义”和“实例关系边”。前者规定哪些对象能关联，后者连接具体实例。

## 对象关系定义

- 按空间、起点对象、终点对象及可选关系名称查询：`queryLinks`；空间分页：`pageGetLinkObjects`。
- 已知关系标识：`getLinkByUniqueIdentifier`；对象的一跳关系：`getLinksByOntology`；对象定义的关系图：`getLinkGraph`。
- 创建：`createLink`；修改：`updateLink`；删除：`deleteLink`。
- 分类：`getLinkCategoryTree`、`listLinkCategories`、`createLinkCategory`、`updateLinkCategory`、`deleteLinkCategory`。

创建关系定义时，`createLink` 必填 `name`、`apiName`、`ontologyUniqueIdentifierFrom`、`ontologyUniqueIdentifierTo`、`type`、`spaceId`；`categoryId` 和 `description` 可选。方向由起点 `ontologyUniqueIdentifierFrom` 指向终点 `ontologyUniqueIdentifierTo`，没有单独的方向参数。先核对空间是否存在、两端对象是否存在且其归属符合用户指定的建模范围；传分类时还要核对分类属于 `spaceId` 对应空间。关系类型只使用服务端支持值：`COMPOSITION`、`RECONNAISSANCE`、`STRIKE`、`COORDINATION`、`POSSESSION`、`ATTRIBUTION`、`OTHER`。

两端对象都属于所选空间时，创建前用 `queryLinks` 查询同一方向的已有关系，并核对 `name` 与 `apiName`；该工具只会匹配所选空间内的两端对象。跨空间关系按 `spaceId` 使用 `pageGetLinkObjects` 查询候选关系，再用 `getLinkByUniqueIdentifier` 核对两端和名称。两端对象之间可以有不同关系，不要因为已存在任意一条关系就阻止创建；若名称或 API 名称重复，先核对用户是否要复用或修改已有关系。`createLink` 不返回关系标识，创建后用上述查询工具回查。

关系分类属于空间。先用 `getLinkCategoryTree` 或 `listLinkCategories` 查现有分类；该空间完全没有分类时，`createLinkCategory.parentId=0` 创建唯一根节点。已有根节点时，新增分类的 `parentId` 使用该空间现有分类 ID。删除分类会连同子孙分类一起删除；分类下仍有关联关系时，服务端会拒绝删除。

## 实例关系边

- 单实例全部关系：`getEntityLinksByPrimaryKey`。
- 两实例间关系：`getEntityLinksBetween`。
- 批量实例关系：`getAllLinksByEntityIds`。
- 新建或修改边：`updateEntityRelation`；关系定义不存在时不得绕过定义直接建边。

建边前按关系定义核对两端对象及实例主键；用实例查询确认两端实例确实存在。`updateEntityRelation` 在图库缺少端点节点时会补建节点，不等于已校验数据湖中的实例行。新建边通常传 `status=ENABLE`；工具的 `status` 参数必填，可选 `ENABLE`、`DISABLE`、`DELETE`。

`visibilityWindowsJson` 是 JSON 数组字符串，窗口的 `startTime`、`endTime` 用毫秒时间戳表示；两个时间都提供时，检查 `startTime < endTime`。完整更新时，不传窗口会清空原窗口；修改已有边且需要保留未填写的窗口时传 `partialUpdate=true`。调用后通过 `getEntityLinksBetween` 回查状态和可见窗口。

`status=DELETE` 是将实例关系边标为 `DELETE` 状态，关系定义仍保留。`deleteLink` 删除关系定义，并删除该定义对应的全部实例关系边；关系被行为引用时，服务端会拒绝删除。执行删除前核对目标关系标识及受影响的实例边。

