package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.dto.EntityNodeExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.EntityRelationExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyActionExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyCreateDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyFunctionDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyInstancesExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyLinkDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyMetaDataDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyPropertyDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceCreateDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceDTO;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.param.OntologyCategoryCreateParam;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.model.AxiomType;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class OntologyOwlCodecTest {

    private final OntologyOwlCodec codec = new OntologyOwlCodec(new ObjectMapper());

    @Test
    void roundTripsSpaceWithLinksFunctionsAndActions() throws Exception {
        var person = objectInSpace("person", "人员", 42);
        var group = objectInSpace("group", "分组", "7");
        var space = OntologySpaceCreateDTO.builder()
                .ontologySpace(OntologySpaceDTO.builder().apiName("demo").displayName("测试空间").build())
                .ontologyCategory(OntologyCategoryCreateParam.builder().name("分类").build())
                .ontologies(List.of(person, group))
                .links(List.of(OntologyLinkDTO.builder().apiName("membership").name("归属")
                        .ontologyNameFrom("人员").ontologyNameTo("分组")
                        .entityRelations(List.of(EntityRelationExportDTO.builder()
                                .entityPrimaryKeyFrom("42").entityPrimaryKeyTo("7").status(Status.ENABLE).build()))
                        .build()))
                .functions(List.of(OntologyFunctionDTO.builder().functionApi("lookup").version("1").build()))
                .actions(List.of(OntologyActionExportDTO.builder().actionApi("lookupAction").functionApi("lookup").build()))
                .build();
        var ontology = codec.encodeSpace(space);
        assertEquals(1, ontology.getAxiomCount(AxiomType.OBJECT_PROPERTY_ASSERTION));
        var output = new ByteArrayOutputStream();
        codec.write(ontology, output);
        var file = upload(output.toByteArray());
        assertEquals(space, codec.decodeSpace(file));
        assertThrows(BusinessException.class, () -> codec.decode(file, 1));
    }

    private OntologyCreateDTO objectInSpace(String apiName, String displayName, Object primaryKey) {
        return OntologyCreateDTO.builder()
                .metadata(OntologyMetaDataDTO.builder().apiName(apiName).displayName(displayName)
                        .ontologySpaceName("测试空间").groupNames(Set.of()).build())
                .instances(OntologyInstancesExportDTO.builder().nodes(List.of(
                        EntityNodeExportDTO.builder().primaryKey(primaryKey).build())).build())
                .build();
    }

    @Test
    void roundTripsObjectWithGroupedInstances() throws Exception {
        var object = OntologyCreateDTO.builder()
                .metadata(OntologyMetaDataDTO.builder().apiName("person").displayName("人员")
                        .ontologySpaceName("测试空间").groupNames(Set.of()).build())
                .properties(List.of(
                        OntologyPropertyDTO.builder().apiName("age").dataType(OntologyDataTypeEnum.Int).build(),
                        OntologyPropertyDTO.builder().apiName("longitude").storageGroup("track")
                                .dataType(OntologyDataTypeEnum.Double).build()))
                .instances(OntologyInstancesExportDTO.builder().nodes(List.of(
                        EntityNodeExportDTO.builder().primaryKey(42).displayName("张三")
                                .properties(Map.of("age", 25))
                                .relatedTables(Map.of("track", List.of(Map.of("longitude", 116.4),
                                        Map.of("longitude", 116.5))))
                                .build())).build())
                .build();
        var ontology = codec.encode(List.of(object));
        assertEquals(3, ontology.getAxiomCount(AxiomType.DATA_PROPERTY_ASSERTION));
        assertEquals(2, ontology.getAxiomCount(AxiomType.OBJECT_PROPERTY_ASSERTION));
        var output = new ByteArrayOutputStream();
        codec.write(ontology, output);
        assertEquals(List.of(object), codec.decode(upload(output.toByteArray()), null));
        assertThrows(BusinessException.class, () -> codec.decodeSpace(upload(output.toByteArray())));
    }

    @Test
    void importsStandardNamedClassAndDatatypePropertyIntoTargetSpace() {
        var file = upload("""
                <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
                         xmlns:rdfs="http://www.w3.org/2000/01/rdf-schema#"
                         xmlns:owl="http://www.w3.org/2002/07/owl#">
                  <owl:Class rdf:about="https://example.org/Person">
                    <rdfs:label>人员</rdfs:label>
                  </owl:Class>
                  <owl:DatatypeProperty rdf:about="https://example.org/age">
                    <rdfs:domain rdf:resource="https://example.org/Person"/>
                    <rdfs:range rdf:resource="http://www.w3.org/2001/XMLSchema#int"/>
                  </owl:DatatypeProperty>
                </rdf:RDF>
                """.getBytes(StandardCharsets.UTF_8));
        assertThrows(BusinessException.class, () -> codec.decode(file, null));
        var object = codec.decode(file, 1).getFirst();
        assertEquals("人员", object.getMetadata().getDisplayName());
        assertEquals("age", object.getProperties().getFirst().getApiName());
        assertEquals(OntologyDataTypeEnum.Int, object.getProperties().getFirst().getDataType());
    }

    private MockMultipartFile upload(byte[] bytes) {
        return new MockMultipartFile("file", "person.owl", "application/rdf+xml", bytes);
    }
}
