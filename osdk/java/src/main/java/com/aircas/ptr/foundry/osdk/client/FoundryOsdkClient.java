package com.aircas.ptr.foundry.osdk.client;

import com.aircas.ptr.foundry.osdk.ApiClient;
import com.aircas.ptr.foundry.osdk.api.OpenApiActionApi;
import com.aircas.ptr.foundry.osdk.api.OpenApiFunctionApi;
import com.aircas.ptr.foundry.osdk.api.OpenApiMetaApi;
import com.aircas.ptr.foundry.osdk.api.OpenApiPropertyApi;
import com.aircas.ptr.foundry.osdk.api.OpenApiRelationApi;
import com.aircas.ptr.foundry.osdk.api.OpenApiSchedulingApi;

/**
 * 对象服务 OpenAPI SDK 入口：聚合生成的 6 个分组 API，统一配置 baseUrl 与 X-API-Key。
 * baseUrl 需带服务上下文路径，例如 http://localhost:37002/ontology。
 */
public final class FoundryOsdkClient {

    private final ApiClient apiClient;
    private final OpenApiMetaApi meta;
    private final OpenApiActionApi action;
    private final OpenApiFunctionApi function;
    private final OpenApiPropertyApi property;
    private final OpenApiRelationApi relation;
    private final OpenApiSchedulingApi scheduling;

    private FoundryOsdkClient(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.meta = new OpenApiMetaApi(apiClient);
        this.action = new OpenApiActionApi(apiClient);
        this.function = new OpenApiFunctionApi(apiClient);
        this.property = new OpenApiPropertyApi(apiClient);
        this.relation = new OpenApiRelationApi(apiClient);
        this.scheduling = new OpenApiSchedulingApi(apiClient);
    }

    public static Builder builder() {
        return new Builder();
    }

    public ApiClient apiClient() {
        return apiClient;
    }

    public OpenApiMetaApi meta() {
        return meta;
    }

    public OpenApiActionApi action() {
        return action;
    }

    public OpenApiFunctionApi function() {
        return function;
    }

    public OpenApiPropertyApi property() {
        return property;
    }

    public OpenApiRelationApi relation() {
        return relation;
    }

    public OpenApiSchedulingApi scheduling() {
        return scheduling;
    }

    public static final class Builder {
        private String baseUrl = "http://localhost:37002/ontology";
        private String apiKey;

        private Builder() {
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public FoundryOsdkClient build() {
            if (baseUrl == null || baseUrl.isBlank()) {
                throw new IllegalArgumentException("baseUrl 不能为空");
            }
            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalArgumentException("apiKey 不能为空");
            }
            ApiClient apiClient = new ApiClient();
            apiClient.setBasePath(baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl);
            apiClient.setApiKey(apiKey);
            return new FoundryOsdkClient(apiClient);
        }
    }
}
