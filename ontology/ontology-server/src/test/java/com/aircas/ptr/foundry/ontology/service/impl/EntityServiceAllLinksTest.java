package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.document.EntityNode;
import com.aircas.ptr.foundry.ontology.model.document.EntityRelation;
import com.aircas.ptr.foundry.ontology.model.param.EntityIdsQueryParam;
import com.aircas.ptr.foundry.ontology.repository.arangodb.EntityRelationRepository;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyPropertyMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EntityServiceAllLinksTest {

    @Test
    void returnsOnlyEntitiesWithRelationsWhenResultsAreMixed() {
        var repository = mock(EntityRelationRepository.class);
        var propertyMapper = mock(OntologyPropertyMapper.class);
        var service = new EntityServiceImpl();
        ReflectionTestUtils.setField(service, "relationRepository", repository);
        ReflectionTestUtils.setField(service, "propertyMapper", propertyMapper);
        when(propertyMapper.selectList(any())).thenReturn(List.of());

        var from = EntityNode.builder().ontologyUniqIdentifier("ontology").primaryKey(1L).build();
        var to = EntityNode.builder().ontologyUniqIdentifier("other").primaryKey(3L).build();
        var relation = EntityRelation.builder().from(from).to(to).build();
        when(repository.queryAllRelationsByEntities(eq("ontology"), anyList()))
                .thenReturn(List.of(relation));

        var query = EntityIdsQueryParam.builder()
                .ontologyUniqueIdentifier("ontology")
                .entityPrimaryKeys(List.<Object>of(1L, 2L))
                .build();
        var result = service.getAllLinksByEntityIds(List.of(query));

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getEntityPrimaryKey());
        assertEquals(1, result.get(0).getLinks().size());
    }

    @Test
    void returnsEmptyListWhenNoEntityHasRelations() {
        var repository = mock(EntityRelationRepository.class);
        var propertyMapper = mock(OntologyPropertyMapper.class);
        var service = new EntityServiceImpl();
        ReflectionTestUtils.setField(service, "relationRepository", repository);
        ReflectionTestUtils.setField(service, "propertyMapper", propertyMapper);
        when(propertyMapper.selectList(any())).thenReturn(List.of());
        when(repository.queryAllRelationsByEntities(eq("ontology"), anyList()))
                .thenReturn(List.of());

        var query = EntityIdsQueryParam.builder()
                .ontologyUniqueIdentifier("ontology")
                .entityPrimaryKeys(List.<Object>of(1L, 2L))
                .build();

        assertTrue(service.getAllLinksByEntityIds(List.of(query)).isEmpty());
    }
}
