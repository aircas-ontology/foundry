package com.aircas.ptr.foundry.ontology.repository.milvus;

import com.alibaba.fastjson2.JSON;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * OpenAI 兼容的 /v1/embeddings 客户端（vLLM、TEI、Ollama 均适用）。
 * <p>
 * 没走 Spring AI：ontology-server 未引入 embedding starter，且 HttpUtil 不支持自定义请求头，
 * 这里自带一个短超时客户端——向量服务属于外部依赖，不能沿用 HttpUtil 的 180s 超时。
 */
@Slf4j
@Component
public class EmbeddingClient {

    private static final MediaType JSON_MEDIA = MediaType.parse("application/json;charset=utf-8");

    @Value("${foundry.integration.embedding.base-url:}")
    private String baseUrl;
    @Value("${foundry.integration.embedding.model:}")
    private String model;
    @Value("${foundry.integration.embedding.api-key:}")
    private String apiKey;
    @Value("${foundry.integration.embedding.path:/v1/embeddings}")
    private String path;
    @Value("${foundry.integration.embedding.timeout-ms:8000}")
    private long timeoutMs;

    private volatile OkHttpClient httpClient;

    public boolean isConfigured() {
        return StringUtils.isNotBlank(baseUrl) && StringUtils.isNotBlank(model);
    }

    public List<Float> embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    public List<List<Float>> embedBatch(List<String> texts) {
        if (!isConfigured()) {
            throw new IllegalStateException("embedding 服务未配置：foundry.integration.embedding.base-url / model");
        }
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("input", texts);

        Request.Builder builder = new Request.Builder()
                .url(StringUtils.removeEnd(baseUrl.trim(), "/") + path)
                .post(RequestBody.create(JSON_MEDIA, JSON.toJSONString(body)));
        if (StringUtils.isNotBlank(apiKey)) {
            builder.addHeader("Authorization", "Bearer " + apiKey);
        }

        try (Response response = client().newCall(builder.build()).execute()) {
            String respStr = response.body() == null ? "" : response.body().string();
            if (!response.isSuccessful()) {
                throw new IllegalStateException("embedding 调用失败, code=" + response.code() + ", body=" + respStr);
            }
            EmbeddingResp parsed = JSON.parseObject(respStr, EmbeddingResp.class);
            if (parsed == null || parsed.getData() == null || parsed.getData().size() != texts.size()) {
                throw new IllegalStateException("embedding 返回条数不匹配, expect=" + texts.size() + ", body=" + respStr);
            }
            // 服务允许乱序返回：按 index 落位，否则会把 A 行的向量写到 B 行上（静默脏投影）
            boolean positioned = parsed.getData().stream().allMatch(
                    item -> item.getIndex() != null && item.getIndex() >= 0 && item.getIndex() < texts.size());
            List<List<Float>> vectors = new ArrayList<>(Collections.nCopies(texts.size(), null));
            for (int i = 0; i < parsed.getData().size(); i++) {
                EmbeddingItem item = parsed.getData().get(i);
                if (item.getEmbedding() == null || item.getEmbedding().isEmpty()) {
                    throw new IllegalStateException("embedding 返回空向量, body=" + respStr);
                }
                vectors.set(positioned ? item.getIndex() : i, item.getEmbedding());
            }
            if (vectors.contains(null)) {
                throw new IllegalStateException("embedding 返回的 index 有重复, expect=" + texts.size() + ", body=" + respStr);
            }
            return vectors;
        } catch (IOException e) {
            throw new IllegalStateException("embedding 调用异常: " + e.getMessage(), e);
        }
    }

    private OkHttpClient client() {
        OkHttpClient current = httpClient;
        if (current == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = new OkHttpClient().newBuilder()
                            .connectTimeout(5, TimeUnit.SECONDS)
                            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                            .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                            .build();
                }
                return httpClient;
            }
        }
        return current;
    }

    @Data
    public static class EmbeddingResp {
        private List<EmbeddingItem> data;
    }

    @Data
    public static class EmbeddingItem {
        private List<Float> embedding;
        private Integer index;
    }
}
