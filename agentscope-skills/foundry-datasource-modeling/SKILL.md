---
name: foundry-datasource-modeling
description: 查询和维护 Foundry 外部数据源连接，扫描 schema、表、列和外键，并从外部数据源构建对象及数据湖表。用户提到数据库连接、表结构、字段映射、自动建模或数据湖表时使用。
---

# Foundry 数据源建模

数据源连接、外部数据库表和数据湖实体表是三个不同层次：外部数据源用于扫描和读取表结构，数据湖实体表用于对象实例落库，数据源构建对象只创建结构和映射，不会自动搬运外部实例数据。

## 工具路由

### 数据源连接配置

- 轻量查询启用数据源：`searchDatasources`。
- 分页查询全部数据源：`pageDatasources`。
- 查询单个连接详情：`getDatasourceDetail`。
- 测试连接：`testDatasourceConnection`。
- 创建、更新、删除：`createDatasource`、`updateDatasource`、`deleteDatasource`。

创建或更新前先调用 `testDatasourceConnection`。查询结果不包含密码。数据源名称允许重复，不能仅凭名称选择生产数据源，应展示 `id`、类型、主机、数据库和状态让用户确认。

一个对象空间最多绑定一条数据源。临时停用使用 `updateDatasource` 将 `status` 设为 `0`；删除数据源配置是物理删除，不会删除外部数据库本身。

### 外部数据库结构扫描

数据源已经绑定空间时使用按空间工具：

- `listSchemasBySpace`
- `listTablesBySpace`
- `listTablesColumnsBySpace`

数据源尚未绑定空间时使用按数据源工具：

- `listSchemasByDatasource`
- `listTablesByDatasource`
- `listTablesColumnsByDatasource`

扫描流程必须先取得 `schemaName`，再查询表，最后查询选中表的列和外键候选。MySQL/MariaDB 的 schema 参数实际使用 catalog；其他数据库按 schema 处理。表名区分大小写。

外键候选有两种来源：

- `DECLARED`：数据库中声明的外键。
- `HEURISTIC`：按同名 `_id` 列推断的外键。

`HEURISTIC` 只能作为候选，必须让用户确认后才能用于主子表映射或业务关系。

### 外部表快速扫描

- `scanTableComments`：按数据源扫描表名和表注释。
- `scanTableColumns`：按数据源和表名扫描列、注释、数据库类型和主键。

快速扫描用于初步检索；需要 schema、字段数和外键候选时，使用按空间或按数据源的结构扫描工具。

### 数据湖实体表

- `pageDataLakeTables`：查询空间下已经创建的对象主表和子表。
- `getDataLakeTableColumns`：查询数据湖物理表的列、类型、注释和主键。
- `dropDataLakeTable`：删除整张数据湖表。
- `dropDataLakeColumns`：删除数据湖表中的列。

数据湖 schema 固定使用对象空间的 `apiName`，`dataSourceId` 在这些工具中表示数据湖物理表名，不是外部数据源 ID。不要把 `scanTableColumns` 的外部表结果和 `getDataLakeTableColumns` 的数据湖表结果混用。

## 数据源连接规则

`createDatasource` 的 `paramJson` 是 JSON 字符串，主要字段包括：

- `name`、`dbType`、`jdbcUrl`：必填。
- `username`、`password`：除 `SQLITE` 外新增时必填。
- `spaceId`：可选，但一个空间最多绑定一条数据源。
- `driverClass`、`host`、`port`、`dbName`、`schemaName`、`description`、`status`：可选。
- `status`：`1` 启用，`0` 禁用，默认启用。

支持的数据库类型以服务端驱动为准，常见值包括 `POSTGRESQL`、`MYSQL`、`MARIADB`、`ORACLE`、`SQLSERVER`、`SQLITE`。`SQLITE` 不使用账号密码，需要有效的 SQLite 文件 JDBC 地址；当前 MCP 工具不提供文件上传，不能虚构上传结果。

`updateDatasource` 是覆盖更新：除密码外，其他字段按入参覆盖，传空值可能清空原字段；密码为空或不传表示沿用原密码。因此更新前必须先调用 `getDatasourceDetail`，基于完整配置修改后提交。

`testDatasourceConnection` 可以只传已保存的 `id`，也可以传 `paramJson`；同时传两者时，以已保存配置为基础，用 JSON 中的非空字段覆盖后试连。测试只建立 JDBC 连接并读取数据库版本，不执行 SQL，不写库。

## 从外部表构建对象

使用 `buildObjectFromDatasource`，其 `paramJson` 是 JSON 字符串，一次只创建一个对象。

流程：

1. 确认空间、数据源、`schemaName`、对象展示名和 `apiName`。
2. 调用 schema、表和列扫描工具，确认主表、子表、属性、主键和外键。
3. 向用户展示对象、属性、类型、主键、标题字段和主子表关系草案。
4. 用户确认后调用 `buildObjectFromDatasource`。
5. 回查对象、属性、数据湖表和数据源映射。
6. 需要同步外部实例时，另行配置数据管道或导入实例；该工具不会自动搬运数据。

### 构建参数约束

- `spaceId`、`schemaName`、`displayName`、`apiName`、`tables` 必填。
- `apiName` 必须匹配 `^[a-zA-Z_$][a-zA-Z0-9_$]{0,62}$`。
- `tables` 至少一张，且恰好一张 `master=true`；只选一张表时它就是主表。
- 多表时每张子表必须提供一条 `foreignKeys`，字段为 `masterTable`、`masterColumn`、`childTable`、`childColumn`。
- 外键列不要求勾选为属性；未勾选的一侧仍可能作为物理管道列创建。
- `sourceTableName`、`sourceColumnName` 用于溯源，未传时回退为实际表名或列名。

主表物理表名使用对象 `apiName`，主表属性的 `storageGroup` 为 `main`。子表使用外部表名作为逻辑存储分组，数据湖物理表按对象和分组生成；过长时服务端会截断并追加哈希。

### 类型和主键

属性 `dataType` 使用平台类型：

`String`、`Int`、`Long`、`Float`、`Double`、`Decimal`、`Bool`、`Date`、`Timestamp`、`Short`、`Byte`。

优先使用列扫描返回的 `ontologyDataType`。如果显式传入 `dataType`，服务端以传入值为准，不再为该列补扫类型；没有数据源或没有类型时回退为 `String`。不支持的平台类型必须先按对象/属性 Skill 的映射规则转换。

主表最多指定一列 `isPrimaryKey=true`，且只能在主表上。指定的主键只支持 `Int`、`Long`、`String`；未指定时使用平台主键 `id`，类型固定为 `Int`。子表仍使用自己的 `id` 主键。

## 删除和影响控制

- `dropDataLakeTable` 会执行 `DROP TABLE`，表结构和全部数据都会丢失，并发送表删除事件；不会删除对象元数据。
- `dropDataLakeColumns` 会执行 `DROP COLUMN`，列及其数据都会丢失，并发送列删除事件；不会自动删除属性元数据。
- 删除前必须查询对象属性绑定和数据湖表列，确认不会造成属性映射悬挂。
- 删除数据源连接只删除平台连接配置，不删除外部数据库，也不等同于删除数据湖表。

上述删除操作不可恢复。执行前展示空间、schema、物理表名、列名及影响范围，并在用户明确要求后调用写操作工具。
