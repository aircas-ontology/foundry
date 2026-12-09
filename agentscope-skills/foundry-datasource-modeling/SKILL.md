---
name: foundry-datasource-modeling
description: 查询和维护 Foundry 数据源，扫描 schema、表、列并从数据源构建对象。用户提到数据库连接、表结构、字段映射、自动建模或数据湖表时使用。
---

# Foundry 数据源建模

## 查询与连接

- 搜索可用数据源：`searchDatasources`；分页和详情：`pageDatasources`、`getDatasourceDetail`。
- 创建或更新前调用 `testDatasourceConnection`；成功后才调用 `createDatasource` 或 `updateDatasource`。
- 浏览结构优先使用按数据源范围的 `listSchemasByDatasource`、`listTablesByDatasource`、`listTablesColumnsByDatasource`；仅已明确空间时使用对应 `BySpace` 工具。
- 快速扫描已有连接可用 `scanTableComments`、`scanTableColumns`。

不得在回复中回显密码、token 或完整敏感连接串。名称相似的数据源返回候选，不自行选择生产库。

## 从表建模

1. 确认空间、数据源、schema 和表。
2. 读取表列、主键和外键；向用户展示对象名、属性、类型映射、主键和标题键草案。
3. 得到确认后调用 `buildObjectFromDatasource`。
4. 回查对象与属性，确认数据源绑定和主键正确；外键关系不要未经确认自动创建为业务关系。

删除数据源、`dropDataLakeTable`、`dropDataLakeColumns` 会影响现有映射或数据，必须说明影响并二次确认。删除前先检查对象属性绑定。

