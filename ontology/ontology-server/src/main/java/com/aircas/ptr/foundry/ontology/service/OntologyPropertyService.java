package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.PropertyCategory;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.baomidou.mybatisplus.spring.service.IService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.Valid;
import java.util.List;

public interface OntologyPropertyService extends IService<OntologyProperty> {

    void batchCreateProperties(List<OntologyPropertyCreateParam> propertyCreateParam);

    void deleteProperty(String propertyUniqueIdentifier);

    void createProperty(OntologyPropertyCreateParam propertyCreateParam);

    void updateProperty(OntologyPropertyUpdateParam propertyUpdateParam);

    void batchUpdateProperties(OntologyPropertyBatchUpdateParam param);

    /** properties 为空时只保存子存储分组关联，对象由 ontologyUniqueIdentifier 指定 */
    void batchUpdateProperties(OntologyPropertyBatchUpdateParam param, String ontologyUniqueIdentifier);

    List<OntologyPropertyDetailVO> getPropertyDetailByOntologyId(String ontologyUniqueIdentifier);

    List<OntologyPropertyInfoVO> getPropertyInfoByOntologyId(String ontologyUniqueIdentifier);

    List<OntologyPropertyInfoVO> getByCategoryId(Integer spaceId, Integer categoryId);

    OntologyPropertyDetailVO getPropertyDetailById(String uniqueIdentifier);

    List<OntologyPropertyDetailVO> getPropertiesDetailById(List<String> uniqueIdentifiers);

    List<OntologyPropertyVisibilityVO> getPropertyVisibility(String ontologyUniqueIdentifier);

    void updatePropertyVisibility(OntologyPropertyVisibilityUpdateParam param);

    AutoBindDatasourceResultVO autoBindDatasource(String ontologyIdentifier);

    List<String> getStorageGroup(String ontologyUniqueIdentifier);

    void notifyBuildPipeline(String ontologyIdentifier);

    void createCategory(PropertyCategoryCreateParam param);

    PropertyCategoryVO getCategory(String ontologyUniqueIdentifier);

    List<PropertyCategory> getPropertyCategoryList(String ontologyUniqueIdentifier);

    void deleteCategory(PropertyCategoryDeleteParam param);

    void updateCategory(PropertyCategoryUpdateParam param);

    void createMetadataSchema(PropertyMetadataSchemaCreateParam param);

    void updateMetadataSchema(PropertyMetadataSchemaUpdateParam param);

    void deleteMetadataSchema(PropertyMetadataSchemaDeleteParam param);

    JsonNode getMetadataSchema(String ontologyUniqueIdentifier);

    PropertyMetadataSchemaVO getMetadataSchemaTree(String ontologyUniqueIdentifier);
}
