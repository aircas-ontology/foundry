package com.aircas.ptr.foundry.ontology.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import com.aircas.ptr.foundry.ontology.model.param.GlobalSearchParam;
import com.aircas.ptr.foundry.ontology.model.param.VectorSearchParam;
import com.aircas.ptr.foundry.ontology.repository.milvus.EmbeddingClient;
import com.aircas.ptr.foundry.ontology.repository.milvus.MilvusVectorClient;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class SearchServiceAccessTest {

    @Test
    void globalSearchSkipsAllIndicesWithoutReadPermission() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        AuthorizationService authorization = mock(AuthorizationService.class);
        when(authorization.readableSpaceIds(any())).thenReturn(List.of());
        GlobalSearchServiceImpl service = new GlobalSearchServiceImpl(client, authorization);

        assertTrue(service.search(new GlobalSearchParam("example", null, null)).isEmpty());

        verify(client, never()).search(any(co.elastic.clients.elasticsearch.core.SearchRequest.class),
                any(Class.class));
    }

    @Test
    void vectorSearchSkipsAllCollectionsWithoutReadPermission() {
        MilvusVectorClient milvus = mock(MilvusVectorClient.class);
        EmbeddingClient embedding = mock(EmbeddingClient.class);
        AuthorizationService authorization = mock(AuthorizationService.class);
        when(milvus.isEnabled()).thenReturn(true);
        when(embedding.isConfigured()).thenReturn(true);
        when(embedding.embed("example")).thenReturn(List.of(1.0f));
        when(authorization.readableSpaceIds(any())).thenReturn(List.of());
        VectorSearchServiceImpl service = new VectorSearchServiceImpl();
        ReflectionTestUtils.setField(service, "milvus", milvus);
        ReflectionTestUtils.setField(service, "embedding", embedding);
        ReflectionTestUtils.setField(service, "authorizationService", authorization);

        assertTrue(service.search(new VectorSearchParam("example", null, null, null)).isEmpty());

        verify(milvus, never()).search(any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void globalSearchOnlyQueriesReadableResourceIndices() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        AuthorizationService authorization = mock(AuthorizationService.class);
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.SPACE)).thenReturn(List.of(10));
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.OBJECT)).thenReturn(List.of());
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.RELATION)).thenReturn(List.of(20));
        SearchResponse<java.util.Map> response = mock(SearchResponse.class);
        HitsMetadata<java.util.Map> hits = mock(HitsMetadata.class);
        when(response.hits()).thenReturn(hits);
        when(hits.hits()).thenReturn(List.of());
        when(client.search(any(SearchRequest.class), eq(java.util.Map.class))).thenReturn(response);

        new GlobalSearchServiceImpl(client, authorization)
                .search(new GlobalSearchParam("example", null, null));

        ArgumentCaptor<SearchRequest> request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(client).search(request.capture(), eq(java.util.Map.class));
        assertEquals(2, request.getValue().index().size());
        assertTrue(request.getValue().index().stream().anyMatch(index -> index.contains("space")));
        assertTrue(request.getValue().index().stream().anyMatch(index -> index.contains("link")));
    }

    @Test
    void vectorSearchOnlyQueriesReadableResourceCollections() {
        MilvusVectorClient milvus = mock(MilvusVectorClient.class);
        EmbeddingClient embedding = mock(EmbeddingClient.class);
        AuthorizationService authorization = mock(AuthorizationService.class);
        when(milvus.isEnabled()).thenReturn(true);
        when(embedding.isConfigured()).thenReturn(true);
        when(embedding.embed("example")).thenReturn(List.of(1.0f));
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.SPACE)).thenReturn(List.of(10));
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.OBJECT)).thenReturn(List.of());
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.RELATION)).thenReturn(List.of(20));
        when(authorization.readableSpaceIds(AuthorizationService.ResourceType.ACTION)).thenReturn(List.of());
        when(milvus.search(any(), any(), anyList(), any(), anyInt(), anyList())).thenReturn(List.of());
        VectorSearchServiceImpl service = new VectorSearchServiceImpl();
        ReflectionTestUtils.setField(service, "milvus", milvus);
        ReflectionTestUtils.setField(service, "embedding", embedding);
        ReflectionTestUtils.setField(service, "authorizationService", authorization);
        ReflectionTestUtils.setField(service, "spaceCollection", "space_collection");
        ReflectionTestUtils.setField(service, "linkCollection", "link_collection");

        service.search(new VectorSearchParam("example", null, null, null));

        verify(milvus).search(eq("space_collection"), eq("embedding"), anyList(),
                eq("space_id in [10]"), anyInt(), anyList());
        verify(milvus).search(eq("link_collection"), eq("embedding"), anyList(),
                eq("space_id in [20]"), anyInt(), anyList());
        verify(milvus, times(2)).search(any(), any(), anyList(), any(), anyInt(), anyList());
    }
}
