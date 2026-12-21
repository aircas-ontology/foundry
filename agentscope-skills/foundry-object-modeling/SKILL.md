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

- 只建对象壳：`createOntology`，传 `spaceId`、`displayName`、`apiName`；描述、分组、父对象和分类按需传入。此入口不会自动补对象分类。
- 同时建对象和属性：`buildObjectWithProperties`，传对象定义及 `propertiesJson`。属性元素使用 `OntologyPropertyCreateParam` 结构，必须明确 `displayName`、`apiName`、`dataType`、`storageGroup`、`isPrimaryKey`、`isTitleKey`；`dataType` 使用平台枚举名，如 `String`、`Int`。可传数据源绑定和属性元数据；服务端在一个事务内创建对象、元数据 schema 和属性。未指定对象分类时挂到本空间根分类；没有主键属性时自动增加 `id` 主键属性。
- 同时建对象、属性和关系：`persistOntologyBuild`，传结构化的 `AgentOntologyBuildParam`。`categoryId` 必填，未指定具体分类时先查询对象分类树，使用本空间已有根分类的 ID。属性 `dataType` 使用数据库原生类型字符串，如 `varchar`、`int8`，由服务端转换；此入口的属性不提供数据源绑定字段。关系的 `targetUniqueIdentifier` 必须是同空间已有目标对象的真实 `uniqueIdentifier`，先查询目标对象再填写，不能用对象名或 `apiName` 代替。由文档和多轮对话构建完整草案时可使用此入口，并在保存前核对对象、属性和关系清单。

创建草案至少明确空间、`displayName`、`apiName`、分类选择和属性需求；描述、分组及父对象按实际需要填写，不继承时不传父对象标识。创建前检查同空间的 `displayName`、`apiName` 是否重复。`apiName` 使用稳定的英文代码名，不用临时序号。创建后用 `getOntologyMetaDetail` 回查对象定义，再用 `getPropertyDetailByOntologyId` 核对属性及自动生成的主键；对象详情只包含属性数量，不包含完整属性列表。

## 用户提供表结构时

- 用户给的是表结构文本或建表 SQL、尚未指定平台已连接的数据源时，从列名、原生类型、主键和注释整理属性草案，使用 `buildObjectWithProperties` 创建对象与属性。`propertiesJson` 是 `OntologyPropertyCreateParam[]` 的 JSON 数组字符串，不直接把 SQL 类型名传给 `dataType`。每个属性明确 `storageGroup`（单表通常为 `main`）、`isPrimaryKey` 和 `isTitleKey`；已有主键列须正确标记，避免服务端再生成 `id` 主键。此路径不创建或导入原数据库表的数据。
- 表字段类型按 `foundry-property-modeling` 的“表字段类型映射”规则转换。特别是 `bool/boolean/bit` → `Bool`，不支持的 `json/jsonb` → `String`（JSON 文本），并在属性描述中保留原始类型；不要传原生 `jsonb` 或以 `Map` 冒充支持。
- 用户指定的是平台已连接的真实数据源表时，转用 `foundry-datasource-modeling` 的扫描与 `buildObjectFromDatasource` 流程。该工具会创建数据湖表及属性列映射；扫描到的 `jsonb` 同样会被归一化为 `String`，不能当作原生 `jsonb` 保留。只拿到一段表结构文本时不要调用该工具。

## 修改与删除

- 修改前用 `getOntologyMetaDetail` 读取当前值。`updateOntology` 必须传 `displayName` 和非空的 `groupIdsJson`（分组 ID 的 JSON 数组字符串）；原有 `description`、`icon`、`ontologyCategoryId` 分别回填到 `description`、`icon`、`categoryId`，仅改变用户要修改的字段。省略这些整体覆盖字段会清空原值。若对象当前没有分组，不要编造分组 ID；当前工具不接受空分组数组，应说明该接口限制。
- 删除前核对对象名称、唯一标识及属性、关系、行为、实例的影响。`deleteOntology` 删除单个对象及关联图节点和边，保留实体表；`batchDeleteOntologies` 要求同空间对象 `uniqueIdentifier` 的 JSON 数组字符串，还会删除数据湖中的实例数据。按实际入口说明影响并取得明确确认后再删除。
- 若用户需要保留定义，调用 `exportOntology` 时传对象 `uniqueIdentifier` 和 `exportType=SCHEMA` 导出结构备份；需要同时保留实例数据时使用 `INSTANCE`，不传时工具默认 `INSTANCE`。

## 边界

- 属性细节交给 `foundry-property-modeling`。
- 实例数据交给 `foundry-instance-management`。
- 对象间关系交给 `foundry-relation-management`。

