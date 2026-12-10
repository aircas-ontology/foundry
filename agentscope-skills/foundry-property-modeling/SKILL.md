---
name: foundry-property-modeling
description: 查询和维护 Foundry 对象属性、属性分类、可见性、存储分组及元数据 schema。用户要求新增字段、设计主键/标题键、绑定数据源或修改对象字段时使用。
---

# Foundry 属性建模

先取得对象 `uniqueIdentifier`，再查询现有属性和分类，避免重复或破坏主键约束。

## 工具路由

- 摘要查询：`getPropertyInfoByOntologyId`；完整详情：`getPropertyDetailByOntologyId`。
- 按条件查询：`queryProperties`；单属性详情：`getPropertyDetailById`。
- 创建：`createProperty`；多属性优先 `batchCreateProperties`。
- 修改：`updateProperty`、`batchUpdateProperties`；删除：`deleteProperty`。
- 分类：`getPropertyCategoryTree`、`createPropertyCategory`、`updatePropertyCategory`、`deletePropertyCategory`。
- 可见性：`getPropertyVisibility`、`updatePropertyVisibility`。
- 存储分组：`getStorageGroup`；数据源自动绑定：`autoBindDatasource`。
- 元数据 schema：`getMetadataSchemaTree`、`createMetadataSchema`、`updateMetadataSchema`、`deleteMetadataSchema`。

## 建模规则

1. 属性草案包含 `displayName`、`apiName`、`dataType`、`isPrimaryKey`、`isTitleKey`、`storageGroup`、描述和数据源映射。
2. `apiName` 在对象内唯一；主键和标题键应明确，不凭字段名自动决定。
3. 已有实例时，修改数据类型或主键属于高风险变更，先说明兼容性影响并确认。
4. 绑定数据源前核对列类型；创建后回查属性详情。
5. 删除前确认该属性是否为主键、标题键、行为参数来源或查询条件。
6. metadata 只表达确有业务含义的嵌套结构，不为每个普通字段制造 schema。

