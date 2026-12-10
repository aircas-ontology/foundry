---
name: foundry-import-export
description: 导入、导出和迁移 Foundry 空间、对象结构及实例数据。用户提到备份、迁移、批量 JSON 导入、跨空间复制或结构模板时使用。
---

# Foundry 导入导出

## 路由

- 单个或多个对象导出：`exportOntology`；仅结构使用 `SCHEMA`，明确需要实例时才用 `INSTANCE`。
- 对象导入：`importOntologiesFromJson`；导入指定空间：`importOntologiesToSpaceFromJson`。
- 空间导出：`exportOntologySpace`；空间导入：`importOntologySpace`；导入目标空间：`importOntologySpaceToTarget`。

## 流程与校验

1. 导入前解析顶层结构，汇总空间、对象、属性、关系、函数和实例数量，让用户确认目标空间及重名处理预期。
2. 大型实例数据不直接塞进一次工具调用；优先结构导入，再按实例工具分批写入。
3. 导入完成后报告失败对象清单，并抽查对象、属性、关系和实例数量。
4. 导出多个对象时确认它们属于同一空间；默认采用 `SCHEMA` 以控制数据量。
5. 导入内容中的历史函数类型 `BASIC_QUERY`、`COMPOSITE` 不作为可用函数迁移；发现时先报告并要求处理，不能静默导入或改写。

导入是写操作，目标空间或覆盖策略不明确时停止并询问。删除前备份可由本 Skill 配合对应管理 Skill 完成。

