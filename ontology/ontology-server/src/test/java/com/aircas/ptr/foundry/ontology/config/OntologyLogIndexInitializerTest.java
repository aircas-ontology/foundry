package com.aircas.ptr.foundry.ontology.config;

import com.aircas.ptr.foundry.ontology.model.po.OntologyLog;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OntologyLogIndexInitializerTest {

    private final ElasticsearchOperations operations = mock(ElasticsearchOperations.class);
    private final IndexOperations indexOps = mock(IndexOperations.class);
    private final OntologyLogIndexInitializer initializer = new OntologyLogIndexInitializer(operations);

    @Test
    void existingIndexIsNotCreatedAgain() {
        when(operations.indexOps(OntologyLog.class)).thenReturn(indexOps);
        when(indexOps.exists()).thenReturn(true);

        initializer.run(null);

        verify(indexOps, never()).createWithMapping();
    }

    @Test
    void missingIndexIsCreatedWithMapping() {
        when(operations.indexOps(OntologyLog.class)).thenReturn(indexOps);
        when(indexOps.exists()).thenReturn(false);
        when(indexOps.createWithMapping()).thenReturn(true);

        initializer.run(null);

        verify(indexOps).createWithMapping();
    }
}
