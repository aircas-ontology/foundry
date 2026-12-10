---
name: foundry-object-modeling
description: 查询、创建、修改、删除 Foundry 对象定义，支持从用户描述生成对象及属性草案。用户提到对象、本体、实体类型、对象建模或对象结构时使用；实例数据操作使用实例管理技能。
---

# Foundry 对象建模

对象是结构定义，不是实例数据。所有写操作先定位唯一空间，名称查找只用于候选确认，落库使用 `spaceId` 和对象 `uniqueIdentifier`。

## 查询

1. 已知唯一标识：`getOntologyMetaDetail`。
2. 已知空间和对象名：`queryOntologyMetaBySpace`。
3. 只知道关键词：`searchOntologyMeta`，必须尽量传 `spaceId`。
4. 浏览空间内对象：`listOntologyMetaBySpace`。
5. 需要继承结构时：`getOntologyInheritanceTree`。

## 创建

- 只建对象壳：`createOntology`。
- 已明确对象及属性：优先 `buildObjectWithProperties`，一次事务完成对象、元数据 schema 和属性创建。
- 由文档和多轮对话构建完整草案时，可使用 `persistOntologyBuild`，但必须先让用户确认对象、属性、关系清单。

创建草案至少包含：空间、`displayName`、`apiName`、描述、分类、父对象，以及属性清单。`apiName` 使用稳定的英文代码名，不用临时序号。创建后回查对象详情和属性，不以工具调用成功代替验收。

## 修改与删除

- 修改前用 `getOntologyMetaDetail` 读取当前值，再调用 `updateOntology`；避免把未提供的整体覆盖字段意外清空。
- 删除前展示对象名称、唯一标识和可能受影响的属性、关系、行为、实例；得到明确确认后才调用 `deleteOntology` 或 `batchDeleteOntologies`。
- 若用户需要保留定义，先建议用 `exportOntology` 备份。

## 边界

- 属性细节交给 `foundry-property-modeling`。
- 实例数据交给 `foundry-instance-management`。
- 对象间关系交给 `foundry-relation-management`。

