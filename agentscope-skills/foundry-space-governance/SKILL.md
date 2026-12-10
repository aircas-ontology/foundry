---
name: foundry-space-governance
description: 查询、创建、修改、删除 Foundry 对象空间，以及维护对象分组和对象分类。用户提到空间、领域、分组、对象分类或需要为建模选择归属空间时使用。
---

# Foundry 空间治理

先解析目标空间，再执行空间、分组或分类操作。名称可能重复时返回候选项，最终使用 `spaceId`。

## 工具路由

- 浏览空间：`listOntologySpaces`；按名称定位：`queryOntologySpace`。
- 创建空间：`createOntologySpace`；修改：`updateOntologySpace`；统计：`getOntologySpaceStatistic`。
- 查询空间分组：`listGroupsBySpace`。
- 查询对象分类：`listCategoriesBySpace`、`getCategoryTree`；维护分类：`createCategory`、`updateCategory`、`deleteCategory`。
- 子空间、画布仅在用户明确提出时使用 `createSubspace`、`saveSpaceCanvas`、`getSpaceCanvasContent`。

## 规则

1. 后续操作给出空间名但没有 `spaceId` 时，先定位空间；不得猜测。
2. 创建前检查同名空间；先向用户展示拟创建的 `displayName`、`apiName` 和类型。
3. 分类创建前先取分类树，明确父节点；未指定父节点时说明采用的根节点。
4. 修改只更改用户确认的字段。
5. 删除空间或分类前列出目标及影响并取得明确确认；空间删除属于高风险操作。
6. 导入导出不在本 Skill 展开，改用 `foundry-import-export`。

