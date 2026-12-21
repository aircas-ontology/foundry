---
name: foundry-space-governance
description: 查询、创建、修改、删除 Foundry 空间和主题，查询对象分组并维护对象分类。用户提到空间、主题、领域、分组、对象分类或需要为建模选择归属空间时使用。
---

# Foundry 空间治理

先确定目标是普通空间还是主题，再执行空间、分组或分类操作。名称可能重复时返回候选项，最终使用 `spaceId`。

## 工具路由

- 浏览普通空间：`listOntologySpaces` 或 `listOntologySpacesByType(type=0)`；浏览主题：`listOntologySpacesByType(type=1)`。按名称定位：`queryOntologySpace`，再结合按类型查询的结果核实普通空间或主题；该名称查询结果不带 `type`。
- 创建普通空间：`createOntologySpace`；基于父空间创建主题：`createSubspace`。修改：`updateOntologySpace`；统计：`getOntologySpaceStatistic`；删除：`deleteOntologySpace`。
- 查询空间分组：`listGroupsBySpace`。
- 查询对象分类：`listCategoriesBySpace`、`listCategoriesFlat`、`getCategoryTree`；维护分类：`createCategory`、`updateCategory`、`deleteCategory`。
- 画布操作仅在用户提出画布编辑时使用 `getSpaceCanvasContent`、`saveSpaceCanvas`。

## 规则

1. 后续操作给出空间或主题名但没有 `spaceId` 时，先定位并核实类型；不得猜测。`type=0` 是普通空间，`type=1` 是主题。
2. 创建前同时检查 `displayName` 和 `apiName` 是否已存在；两者任一重名都会被服务端拒绝。`createOntologySpace` 只创建普通空间。创建主题须通过 `createSubspace` 指定父空间，并提供选中的源对象及其属性；按需携带实例、关系、函数和行为的选择配置。
3. 新建空间或主题时会自动创建对象分类根节点。创建分类前先取分类树，明确父节点；未指定父节点时使用现有根节点的 `categoryId` 作为 `parentId`。`parentId=0` 仅适用于该空间尚无任何分类的首次根节点创建。
4. `updateOntologySpace` 是整体覆盖更新：先查出原有 `displayName`、`description` 和 `iconUrl`，只改目标字段，其余字段原样回填；省略 `description` 或 `iconUrl` 会清空原值。
5. 对象分组目前只有 `listGroupsBySpace` 查询工具，不要声称可以通过此 Skill 创建、修改或删除分组。
6. 删除空间或分类前列出目标及影响并取得明确确认；空间删除属于高风险操作。
7. 导入导出不在本 Skill 展开，改用 `foundry-import-export`。

