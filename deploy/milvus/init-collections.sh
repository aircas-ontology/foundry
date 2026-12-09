#!/usr/bin/env bash
# =============================================================================
# Milvus 检索投影建库脚本（等价于关系库的 DDL，Milvus 没有 DDL 语言，只能走 REST v2）
#
# 分工：词面检索在 ES，向量检索在这里。所以每个 collection 只有一路 FLOAT_VECTOR，
#       不建 BM25/全文字段 —— 也就不受 "analyzer 建后不可改、只能重建 collection" 的约束。
#
# 6 个 collection 一一对应业务表（不是合成一个）：换 embedding 模型时需要 6 个各自重灌，
# 这是拆分的代价，换来的是 PK 类型可以不同（元数据 Int64=id，实例 VarChar=pk）。
#
# 用法：MILVUS=http://172.16.18.58:19530 DIM=1024 bash init-collections.sh
#       重复执行安全：code=0 成功，已存在会报非 0 并打印出来，不影响其它集合创建。
# =============================================================================
set -uo pipefail

MILVUS="${MILVUS:-http://172.16.18.58:19530}"
DIM="${DIM:-1024}"
DB="${DB:-default}"
# 未开鉴权留空即可；开了鉴权 TOKEN=<user>:<pass> bash init-collections.sh
TOKEN="${TOKEN:-}"
# Authorization 头只在有 token 时才带：空 "Bearer " 会被服务端当成错误凭据拒绝
AUTH=()
if [ -n "$TOKEN" ]; then
  AUTH=(-H "Authorization: Bearer $TOKEN")
fi

echo "MILVUS=$MILVUS DIM=$DIM DB=$DB"
echo "--- 连通性 ---"
curl -s -m 5 "$MILVUS/v2/vectordb/collections/list" -H 'Content-Type: application/json' \
  -d "{\"dbName\":\"$DB\"}" -w '\nhttp_code=%{http_code}\n'

# create <collection> <pk_field_json> <extra_fields_json> <index_json>
create() {
  local name="$1" pk="$2" extra="$3" index="$4"
  local body
  body=$(cat <<EOF
{
  "dbName": "$DB",
  "collectionName": "$name",
  "schema": {
    "autoID": false,
    "enableDynamicField": false,
    "fields": [
      $pk,
      {"fieldName": "space_id", "dataType": "Int64", "isPartitionKey": true},
      {"fieldName": "status", "dataType": "Int16"},
      {"fieldName": "display_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
      {"fieldName": "api_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
      $extra
      {"fieldName": "embed_text", "dataType": "VarChar", "elementTypeParams": {"max_length": "4096"}},
      {"fieldName": "embedding", "dataType": "FloatVector", "elementTypeParams": {"dim": "$DIM"}}
    ]
  },
  "indexParams": [
    $index
  ]
}
EOF
)
  echo "=== create $name ==="
  curl -s -m 20 -X POST "$MILVUS/v2/vectordb/collections/create" \
    -H 'Content-Type: application/json' ${AUTH[@]+"${AUTH[@]}"} \
    -d "$body" -w '\nhttp_code=%{http_code}\n'
  echo "--- load $name ---"
  curl -s -m 60 -X POST "$MILVUS/v2/vectordb/collections/load" \
    -H 'Content-Type: application/json' ${AUTH[@]+"${AUTH[@]}"} \
    -d "{\"collectionName\":\"$name\"}" -w '\nhttp_code=%{http_code}\n'
}

# 元数据 5 类：FLAT 精确检索，量小（几百~几千条）不追求速度，省掉 HNSW 调参
FLAT_INDEX='{"fieldName": "embedding", "indexName": "idx_embedding", "metricType": "COSINE", "indexType": "FLAT"}'
# REST v2 用 params（SDK 侧才叫 extraParams）：2026-12-01 建集合 code:0，但 M/efConstruction 是否生效要靠 describe 索引看
HNSW_INDEX='{"fieldName": "embedding", "indexName": "idx_embedding", "metricType": "COSINE", "indexType": "HNSW", "params": {"M": "16", "efConstruction": "200"}}'

PK_ID='{"fieldName": "pk", "dataType": "Int64", "isPrimary": true}'
PK_STR='{"fieldName": "pk", "dataType": "VarChar", "isPrimary": true, "elementTypeParams": {"max_length": "768"}}'

# 1) 空间
create ontology_space_vec "$PK_ID" \
'{"fieldName": "username", "dataType": "VarChar", "elementTypeParams": {"max_length": "256"}},
 {"fieldName": "space_type", "dataType": "Int16"},
 {"fieldName": "description", "dataType": "VarChar", "elementTypeParams": {"max_length": "2048"}},' \
"$FLAT_INDEX"

# 2) 对象
create ontology_meta_vec "$PK_ID" \
'{"fieldName": "uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "space_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_type", "dataType": "Int16"},
 {"fieldName": "description", "dataType": "VarChar", "elementTypeParams": {"max_length": "2048"}},' \
"$FLAT_INDEX"

# 3) 属性
create ontology_property_vec "$PK_ID" \
'{"fieldName": "uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "ontology_uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "ontology_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_type", "dataType": "Int16"},
 {"fieldName": "property_type", "dataType": "VarChar", "elementTypeParams": {"max_length": "64"}},
 {"fieldName": "description", "dataType": "VarChar", "elementTypeParams": {"max_length": "2048"}},' \
"$FLAT_INDEX"

# 4) 关系
create ontology_link_vec "$PK_ID" \
'{"fieldName": "uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "from_uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "to_uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "from_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "to_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "link_type", "dataType": "VarChar", "elementTypeParams": {"max_length": "64"}},
 {"fieldName": "space_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_type", "dataType": "Int16"},' \
"$FLAT_INDEX"

# 5) 行为（原来既没有 ES 索引也没有 CDC，这次一起补上）
create ontology_action_vec "$PK_ID" \
'{"fieldName": "uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "256"}},
 {"fieldName": "ontology_names", "dataType": "VarChar", "elementTypeParams": {"max_length": "1024"}},
 {"fieldName": "space_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_type", "dataType": "Int16"},
 {"fieldName": "action_kind", "dataType": "VarChar", "elementTypeParams": {"max_length": "32"}},
 {"fieldName": "description", "dataType": "VarChar", "elementTypeParams": {"max_length": "2048"}},' \
"$FLAT_INDEX"

# 6) 实例：量级最大，HNSW；pk 沿用 ES 的 {schema}.{table}.{ontology_uid}.{主键值}
create ontology_instance_vec "$PK_STR" \
'{"fieldName": "ontology_uid", "dataType": "VarChar", "elementTypeParams": {"max_length": "128"}},
 {"fieldName": "ontology_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "512"}},
 {"fieldName": "space_type", "dataType": "Int16"},
 {"fieldName": "schema_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "256"}},
 {"fieldName": "table_name", "dataType": "VarChar", "elementTypeParams": {"max_length": "256"}},
 {"fieldName": "pk_value", "dataType": "VarChar", "elementTypeParams": {"max_length": "256"}},' \
"$HNSW_INDEX"

echo "=== 建完后集合清单 ==="
curl -s -X POST "$MILVUS/v2/vectordb/collections/list" -H 'Content-Type: application/json' \
  -d "{\"dbName\":\"$DB\"}" -w '\nhttp_code=%{http_code}\n'

# 验数（灌完数据后按需手工执行；2xx 受理不等于集合里有东西，要看 count）
# curl -s -X POST "$MILVUS/v2/vectordb/entities/query" -H 'Content-Type: application/json' \
#   -d '{"collectionName":"ontology_meta_vec","filter":"pk > 0","outputFields":["count(*)"]}'
