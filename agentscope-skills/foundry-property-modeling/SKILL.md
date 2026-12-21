---
name: foundry-property-modeling
description: 查询和维护 Foundry 对象属性、属性分类、可见性、存储分组及元数据 schema。用户要求新增字段、设计主键/标题键、绑定数据源或修改对象字段时使用。
---

# Foundry 属性建模

先取得对象 `uniqueIdentifier`，再查询现有属性和分类，避免重复或破坏主键约束。

## 工具路由

- 摘要查询：`getPropertyInfoByOntologyId`；完整详情：`getPropertyDetailByOntologyId`。
- 按条件查询：`queryProperties`；单属性详情：`getPropertyDetailById`。
- 创建：`createProperty`；给已有对象一次追加多个属性时用 `batchCreateProperties`。
- 修改：`updateProperty`、`batchUpdateProperties`；删除：`deleteProperty`。
- 分类：`getPropertyCategoryTree`、`createPropertyCategory`、`updatePropertyCategory`、`deletePropertyCategory`。
- 可见性：`getPropertyVisibility`、`updatePropertyVisibility`。
- 存储分组：`getStorageGroup`；数据湖表和列：`pageDataLakeTables`、`getDataLakeTableColumns`；自动建表及绑定：`autoBindDatasource`。
- 元数据 schema：`getMetadataSchema`、`getMetadataSchemaTree`、`createMetadataSchema`、`updateMetadataSchema`、`deleteMetadataSchema`。

## 建模规则

1. 创建属性时明确 `displayName`、`apiName`、`dataType`、`storageGroup` 和布尔值 `isPrimaryKey`、`isTitleKey`；`apiName` 在对象内唯一，存储分组不能与对象 `apiName` 相同。主键类型仅用 `Int`、`Long` 或 `String`，一个对象最多一个主键、一个标题键。可以先创建未绑定数据湖列的主键；绑定或构建数据管道时再校验表列。不要凭字段名自动决定主键或标题键。
2. `createProperty` 的 `datasourceJson` 是可选的 JSON 对象字符串；`batchCreateProperties` 的 `propertiesJson` 是属性 JSON 数组字符串，每项都要带 `ontologyIdentifier`，数据湖列绑定在各项的 `datasource` 对象中。提交批量属性前检查同一对象的属性名、主键、标题键及表列绑定是否重复。
3. 创建对象时通常已生成属性分类根节点。新增子分类前用 `getPropertyCategoryTree` 取得现有根节点 ID，作为 `createPropertyCategory.parentId`；仅在分类树完全为空时用 `parentId=0`。
4. 修改属性前用 `getPropertyDetailById` 取得完整配置并回填未修改字段；`updateProperty` 和 `batchUpdateProperties` 会重写字段，但底层普通更新对多数 `null` 字段会忽略，不能仅凭省略参数就认定描述、分类或数据湖绑定已清空。`metadata` 清空有单独处理。`batchUpdateProperties.propertiesJson` 是包含非空 `properties` 数组的 JSON 对象字符串；已绑定子表时还要核对 `storageGroupRelations`。已有实例时修改类型或主键，先说明兼容性影响。
5. 删除前检查主键、标题键和行为引用；这三种约束可能阻止删除。创建或修改后用 `getPropertyDetailByOntologyId` 回查属性配置。
6. 属性 `metadata` 用于确有业务含义的附加信息。需要结构化 JSON 对象时先创建对象级元数据 schema，再赋值；schema 之外的键当前允许存在。已有属性赋了 metadata 时，修改或删除 schema 会受限。不要为普通字段机械创建 schema。
7. `getPropertyVisibility` 在主键未绑定数据湖列时可能返回空列表；绑定后只返回与主键同表的属性。空列表不能解释为对象没有属性。

## 属性与数据湖表列关联

这里的“数据源列”指数据湖实体表的物理列。属性绑定里的 `schemaName` 是对象所属空间的 `apiName`，`datasourceId` 是数据湖物理表名，`datasourceColumnName` 是物理列名；它们不是外部数据库连接记录的 ID。先用 `pageDataLakeTables`、`getDataLakeTableColumns` 核对已有表列和类型。

1. **先手动创建属性，再自动建表或关联。** 创建属性时不传 `datasourceJson` / `datasource`。创建成功后检查属性绑定和空间内的数据湖表。若用户只要求定义属性，且没有对应的数据湖表，明确提示：“属性已创建，但数据湖中尚无对应表；要使用实例数据，需要创建表并绑定属性列。可以通过 `autoBindDatasource` 自动完成。”若已有表但属性尚未绑定，提示绑定已有表列。若用户已要求自动关联或建表，调用 `autoBindDatasource`：主键须在 `main` 存储分组且类型为 `Int`、`Long` 或 `String`。该工具会在表不存在时建表，表已存在时匹配或补列，还可能自动将主键设为标题键并发送数据管道事件。调用后检查 `boundCount` 和 `blockedItems`，再回查真实绑定；部分列冲突时可能只绑定一部分。
2. **数据湖表已存在，明确绑定表列。** 先查询空间内实际表和列；创建单个属性时传 `datasourceJson`，批量创建时在每个属性中传 `datasource` 对象，也可创建后通过更新工具绑定。结构均为 `{"schemaName":"空间apiName","datasourceId":"数据湖物理表名","datasourceColumnName":"物理列名"}`。主键绑定必须对应数据湖表真实主键列且类型匹配；其他属性也先核对列存在及类型，避免错误映射。绑定后回查属性详情。

`buildObjectFromDatasource` 是从外部数据库表一次创建对象、属性和数据湖表的另一条流程，使用 `foundry-datasource-modeling`。其中的数字型 `datasourceId` 是外部数据库连接记录 ID，不要传给属性绑定字段。

## 表字段类型映射

`createProperty`、`batchCreateProperties` 和 `buildObjectWithProperties` 的属性 `dataType` 使用 `OntologyDataTypeEnum` 枚举名，不直接传数据库原生类型。当前从表结构建数据湖列时，可直接转换成物理列的常用类型为 `Bool`、`Short`、`Int`、`Long`、`Float`、`Double`、`Decimal`、`String`、`Date`、`Timestamp`；枚举中存在其他名称，不代表从表建模时都能生成对应的物理列。

- `bool/boolean/bit` → `Bool`；`int2/smallint` → `Int`；`int/int4/integer` → `Int`；`int8/bigint` → `Long`；`float4/real` → `Float`；`float8/double` → `Double`；`numeric/decimal` → `Decimal`；`varchar/char/text` → `String`；`date` → `Date`；`timestamp/timestamptz/datetime` → `Timestamp`。按当前 `valueOfJdbcType` 规则转换；不要把 `boolean` 当作 `dataType` 枚举名传入。
- 平台当前不支持原生 `jsonb` 属性类型。用户给出 `json/jsonb` 列时，创建前将属性 `dataType` 设为 `String`，以 JSON 文本表达，并在描述中注明原始类型；数据湖新建列时 `String` 对应 `text`，不是 `jsonb`。若需要按固定 JSON 子字段检索，先将子字段拆成独立属性。
- 其他不能映射的原生类型，当前自动扫描会回退为 `String`。手工构建草案时先检查值能否以文本表达；可以文本化时设置 `dataType=String` 并在描述中标注原始类型，不能可靠文本化时说明限制，不要宣称已保留原类型。不要把 `jsonb` 改传 `Map`：`Map` 虽在枚举中，但当前数据湖建表类型转换没有对应映射。

