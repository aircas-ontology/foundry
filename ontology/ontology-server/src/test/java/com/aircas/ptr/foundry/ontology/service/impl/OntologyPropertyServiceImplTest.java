package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.mq.producer.RabbitMQProducer;
import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.TableFieldMappingMapper;
import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.TableMetadataMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionMappingInMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.PropertyCategoryService;
import com.aircas.ptr.foundry.ontology.service.PropertyMetadataSchemaService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class OntologyPropertyServiceImplTest {

    @Test
    void usesPrimaryKeyAsTitleKeyWhenTitleKeyIsMissing() {
        var service = serviceSpy();
        var primaryKey = new OntologyProperty().setApiName("id").setIsPrimaryKey(1).setIsTitleKey(0);
        doReturn(true).when(service).updateById(primaryKey);

        service.ensureTitleKey("object-1", List.of(primaryKey), primaryKey);

        assertEquals(1, primaryKey.getIsTitleKey());
        verify(service).updateById(primaryKey);
    }

    @Test
    void keepsExplicitTitleKeyAndDoesNotRewritePrimaryKey() {
        var service = serviceSpy();
        var primaryKey = new OntologyProperty().setApiName("id").setIsPrimaryKey(1).setIsTitleKey(0);
        var titleKey = new OntologyProperty().setApiName("name").setIsTitleKey(1);

        service.ensureTitleKey("object-1", List.of(primaryKey, titleKey), primaryKey);

        assertEquals(0, primaryKey.getIsTitleKey());
        verify(service, never()).updateById(primaryKey);
    }

    private OntologyPropertyServiceImpl serviceSpy() {
        return spy(new OntologyPropertyServiceImpl(
                mock(TableMetadataMapper.class),
                mock(TableFieldMappingMapper.class),
                mock(EntityService.class),
                mock(OntologyActionMappingInMapper.class),
                mock(OntologyActionMapper.class),
                mock(OntologyMetaMapper.class),
                mock(OntologySpaceMapper.class),
                mock(PropertyCategoryService.class),
                mock(PropertyMetadataSchemaService.class),
                mock(RabbitMQProducer.class)));
    }
}
