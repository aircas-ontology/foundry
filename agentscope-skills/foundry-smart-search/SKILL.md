---
name: foundry-smart-search
description: 为跨空间、对象、属性、实例、关系、函数和行为的问题选择最快且最准确的 Foundry 查询路径。用户描述模糊、不知道资源类型，或要求跨领域检索时使用。
---

# Foundry 智能查询路由

目标是先缩小范围，再用领域工具确认。唯一标识或主键优先于名称，名称精确匹配优先于模糊词面检索，词面检索优先于语义向量召回。全局搜索和向量搜索都只负责找候选，不能单独作为资源存在、类型或可执行性的证明。

## 查询路由

### 已知空间或资源类型

- 空间：`queryOntologySpace`、`listOntologySpacesByType`。
- 对象：已知空间和对象名称用 `queryOntologyMetaBySpace`；按关键词用 `searchOntologyMeta`；已知唯一标识用 `getOntologyMetaDetail`。
- 属性：`queryProperties`、`getPropertyInfoByOntologyId`、`getPropertyDetailById`。
- 对象关系：`queryLinks`、`getLinksByOntology`、`getLinkByUniqueIdentifier`、`getLinkGraph`。
- 实例：已知主键用 `getEntitiesByIds` 或 `getEntityDetail`；按属性筛选用 `searchEntities`；指定列查询用 `queryInstancePropertyData`。
- 函数：`pageGetFunctions`，新能力限定 `types=CUSTOMIZE,EXTERNAL,CONTAINER`；详情用 `getFunctionDetail`。
- 行为：已知空间和行为名称用 `queryActions`；需要草稿、行为树或按类型筛选用 `pageGetActionByOntologyId`；详情用 `getActionByApi`。

### 完全不知道资源类型

1. 关键词明确、需要词面或包含匹配时使用 `globalSearch`。
2. 名称可能有错别字、漏字、多字、音译变体或近义表达，且词面搜索无结果时使用 `vectorSearch`。
3. 从命中项提取 `type`、空间、对象和唯一标识。
4. 调用对应领域精确工具回查。
5. 只根据精确回查结果回答或执行后续操作。

## 全局词面搜索

工具：`globalSearch`。MCP 入参是 JSON 字符串 `paramJson`：

```json
{"keyword":"舰船","searchType":2,"size":20}
```

字段规则：

- `keyword` 必填。
- `searchType` 可选：`1=空间/主题`、`2=对象`、`3=关系`、`4=属性`、`5=实例`；不传查询五类。
- `size` 可选，默认 100，最大 1000；没有分页参数。

全局搜索使用 Elasticsearch（ES）词面检索。实际索引主要匹配：空间和对象的 `apiName/displayName`、属性的 `apiName/displayName`、实例名称、关系分组名称。它不是对所有业务字段做无限制全文检索。

绑定空间的用户会受到当前用户上下文的空间范围过滤；MCP 调用没有用户上下文时不能假定结果已经按业务用户权限收敛。命中结果为空表示没有匹配，不代表服务异常。

## 向量语义搜索

工具：`vectorSearch`。MCP 入参同样是 JSON 字符串：

```json
{"keyword":"驱逐舰","searchType":2,"size":20,"minScore":0.6}
```

字段规则：

- `keyword` 必填。
- `searchType` 可选：`1=空间/主题`、`2=对象`、`3=关系`、`4=属性`、`5=实例`、`6=行为`；不传查询六类。
- `size` 默认 100，最大 1000；各类型召回后合并排序，最终仍受总数量限制。
- `minScore` 可选，范围 `0~1`，表示余弦相似度下限。

向量搜索使用 Milvus 和 embedding 服务，只做语义召回，不做词面兜底。需要满足：Milvus 已启用、`milvus.uri` 和 embedding 已配置、对应数据已同步到向量库。某类集合未建或未同步时可能返回空结果；服务未启用或 embedding 未配置时属于错误，应单独报告。

MCP 调用通常不带用户身份，向量结果可能是全平台候选，不能直接当作当前用户可见资源。行为命中没有通用 `uniqueIdentifier`，应使用行为 API 和空间回查。

## 命中结果的标识

根据命中类型选择回查字段：

- 空间或主题：使用 `spaceId`、`spaceName` 或空间 `apiName`。
- 对象：使用 `ontologyUniqueIdentifier` 或 `objectId`。
- 属性：使用 `propertyId` 和所属对象唯一标识。
- 关系：使用关系唯一标识或两端对象标识。
- 实例：使用 `ontologyUniqueIdentifier` 加实例主键；`instanceId` 只作为搜索结果中的定位信息。
- 行为：使用行为 API、空间 ID；向量结果中的行为没有通用唯一标识。

命中后必须用领域工具复核名称、空间归属、状态和唯一标识。名称相同的候选项要同时展示类型、空间和标识，让用户选择，不把第一条当作确定结果。

## 准确性和性能

1. 查询尽可能携带 `spaceId`、对象唯一标识和明确的分页或 `size`。
2. 列表先取摘要，选定候选后再取详情；领域列表默认每页 10~20 条，全局和向量搜索使用 `size`，不是分页。
3. 不用向量相似度证明资源确实存在；必须用精确工具复核。
4. 实例、属性和关系可能存在 ES/Milvus 同步延迟；搜索命中或未命中都要以主库精确查询为准。
5. 不做无条件全量实例、全空间关系图或 `INSTANCE` 导出。
6. 查询结果为空时区分三种情况：确实没有匹配、索引尚未同步、向量服务未配置。
7. 最终答复说明查询工具、关键词、资源类型、空间范围、过滤条件、返回上限以及是否已进行精确回查，避免把局部结果表述为全量结论。
