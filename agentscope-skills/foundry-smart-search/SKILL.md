---
name: foundry-smart-search
description: 为跨对象、实例、关系和函数的 Foundry 问题选择最快且最准确的查询路径。用户描述模糊、不知道资源属于哪个对象，或要求跨领域检索时使用。
---

# Foundry 智能查询路由

目标是先缩小范围，再取详情。查询优先级：唯一标识或主键 > 空间内精确名称 > 对象内属性过滤 > 空间内模糊搜索 > 全局关键词搜索 > 向量搜索。

## 路由规则

- 空间：`queryOntologySpace`。
- 对象：`queryOntologyMetaBySpace`；不确定名称时 `searchOntologyMeta`。
- 实例：已知主键用 `getEntitiesByIds`，已知属性用 `searchEntities` 或 `queryInstancePropertyData`。
- 对象关系：`queryLinks` 或 `getLinksByOntology`；实例关系：`getEntityLinksByPrimaryKey` 或 `getEntityLinksBetween`。
- 函数：`pageGetFunctions`，限定 `CUSTOMIZE,EXTERNAL,CONTAINER`；详情用 `getFunctionDetail`。
- 完全不知道资源类型时才用 `globalSearch`；语义相近但关键词不确定时才用 `vectorSearch`。

## 准确性与性能

1. 查询尽可能携带 `spaceId`、对象唯一标识和分页参数。
2. 列表先取摘要，只有选中项再取详情；默认每页 10～20 条。
3. 多个候选项展示名称、类型、空间和唯一标识，请用户选择，不把第一条当答案。
4. 不用向量命中证明资源确实存在；命中后必须用领域精确工具复核。
5. 不做无条件全量实例、全空间关系图或 `INSTANCE` 导出。
6. 最终答复说明查询范围、过滤条件和是否存在分页，避免把局部结果表述为全量结论。

