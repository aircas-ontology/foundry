package com.aircas.ptr.foundry.ontology.repository.milvus;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.common.IndexParam;
import io.milvus.v2.service.vector.request.DeleteReq;
import io.milvus.v2.service.vector.request.QueryReq;
import io.milvus.v2.service.vector.request.SearchReq;
import io.milvus.v2.service.vector.request.UpsertReq;
import io.milvus.v2.service.vector.request.data.FloatVec;
import io.milvus.v2.service.vector.response.QueryResp;
import io.milvus.v2.service.vector.response.SearchResp;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Milvus v2 客户端。建集合与建索引不在这里做，见 deploy/milvus/init-collections.sh。
 * <p>
 * 连接是懒建的：Milvus 未启动时不影响应用启动，真正的失败发生在读写时——
 * 写侧由 {@code VectorSyncServiceImpl} 按"检索投影写失败不影响 ES 主链路"的口径吞掉，
 * 读侧（检索接口）本来就在请求线程里，失败直接抛给上层。
 */
@Slf4j
@Component
public class MilvusVectorClient {

    @Value("${foundry.integration.milvus.enabled:false}")
    private boolean enabled;
    @Value("${foundry.integration.milvus.uri:}")
    private String uri;
    @Value("${foundry.integration.milvus.token:}")
    private String token;
    @Value("${foundry.integration.milvus.db-name:default}")
    private String dbName;

    private final Gson gson = new Gson();
    private volatile MilvusClientV2 client;

    public boolean isEnabled() {
        return disabledReason() == null;
    }

    /** 未就绪的具体原因（配置项名），已就绪返回 null；地址挪出 jar 后开关开了也可能没地址 */
    public String disabledReason() {
        if (!enabled) {
            return "foundry.integration.milvus.enabled=false";
        }
        if (StringUtils.isBlank(uri)) {
            return "foundry.integration.milvus.uri 未配置";
        }
        return null;
    }

    public JsonObject newRow() {
        return new JsonObject();
    }

    public void putVector(JsonObject row, String field, List<Float> vector) {
        JsonArray array = new JsonArray();
        for (Float value : vector) {
            array.add(value);
        }
        row.add(field, array);
    }

    public void upsert(String collection, List<JsonObject> rows) {
        client().upsert(UpsertReq.builder().collectionName(collection).data(rows).build());
    }

    public void deleteByIds(String collection, List<Object> ids) {
        client().delete(DeleteReq.builder().collectionName(collection).ids(ids).build());
    }

    public void deleteByFilter(String collection, String filter) {
        client().delete(DeleteReq.builder().collectionName(collection).filter(filter).build());
    }

    /**
     * 向量检索：单条查询向量，按 COSINE 取 topK。
     * score 即余弦相似度（越大越相似，取值 [-1,1]），entity 为 outputFields 指定的标量字段。
     */
    public List<SearchResp.SearchResult> search(String collection, String vectorField, List<Float> vector,
                                                String filter, int topK, List<String> outputFields) {
        var builder = SearchReq.builder()
                .collectionName(collection)
                .annsField(vectorField)
                .data(List.of(new FloatVec(vector)))
                .topK(topK)
                .outputFields(outputFields)
                .metricType(IndexParam.MetricType.COSINE);
        if (StringUtils.isNotBlank(filter)) {
            builder = builder.filter(filter);
        }
        List<List<SearchResp.SearchResult>> results = client().search(builder.build()).getSearchResults();
        return results == null || results.isEmpty() ? List.of() : results.get(0);
    }

    /**
     * 标量查询（不走向量）：只用于取可见范围这类小结果集，别拿来扫全表。
     */
    public List<Map<String, Object>> query(String collection, String filter, List<String> outputFields, long limit) {
        QueryResp response = client().query(QueryReq.builder()
                .collectionName(collection)
                .filter(filter)
                .outputFields(outputFields)
                .limit(limit)
                .build());
        if (response.getQueryResults() == null) {
            return List.of();
        }
        return response.getQueryResults().stream().map(QueryResp.QueryResult::getEntity).toList();
    }

    private MilvusClientV2 client() {
        MilvusClientV2 current = client;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (client == null) {
                var builder = ConnectConfig.builder().uri(uri).dbName(dbName);
                if (StringUtils.isNotBlank(token)) {
                    builder = builder.token(token);
                }
                client = new MilvusClientV2(builder.build());
                log.info("Milvus 客户端已创建, uri={}, db={}", uri, dbName);
            }
            return client;
        }
    }

    @PreDestroy
    public void destroy() {
        if (client != null) {
            client.close();
        }
    }
}
