package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyCreateDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyMetaDataDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyPropertyDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyRelationDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceCreateDTO;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkTypeEnum;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.formats.RDFXMLDocumentFormat;
import org.semanticweb.owlapi.io.StreamDocumentSource;
import org.semanticweb.owlapi.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import java.io.ByteArrayInputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class OntologyOwlCodec {

    private static final String VOCAB = "urn:aircas:foundry:owl:v1:";
    private static final String XSD = "http://www.w3.org/2001/XMLSchema#";
    private static final IRI OBJECT_PAYLOAD = IRI.create(VOCAB + "objectPayload");
    private static final IRI SPACE_PAYLOAD = IRI.create(VOCAB + "spacePayload");
    private static final IRI SPACE_RESOURCE = IRI.create(VOCAB + "space");
    private final ObjectMapper mapper;

    public OntologyOwlCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public boolean supports(MultipartFile file) {
        var filename = file.getOriginalFilename();
        return filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".owl");
    }

    public OWLOntology encode(List<OntologyCreateDTO> objects) throws Exception {
        var manager = OWLManager.createOWLOntologyManager();
        var ontology = manager.createOntology();
        var factory = manager.getOWLDataFactory();
        var classes = new LinkedHashMap<List<String>, OWLClass>();
        var payload = factory.getOWLAnnotationProperty(OBJECT_PAYLOAD);
        manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(payload));

        for (var object : objects) {
            var metadata = object.getMetadata();
            var type = factory.getOWLClass(objectIri(object));
            var prefix = type.getIRI().toString();
            classes.put(List.of(metadata.getOntologySpaceName(), metadata.getDisplayName()), type);
            manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(type));
            annotate(ontology, type.getIRI(), factory.getRDFSLabel(), metadata.getDisplayName());
            annotate(ontology, type.getIRI(), factory.getRDFSComment(), metadata.getDescription());
            // 保留平台配置及有序数据，以便按现有对象导入模型还原。
            annotate(ontology, type.getIRI(), payload, mapper.writeValueAsString(object));

            var properties = new LinkedHashMap<String, OWLDataProperty>();
            for (var property : orEmpty(object.getProperties())) {
                var owlProperty = factory.getOWLDataProperty(IRI.create(prefix + ":property:" + segment(property.getApiName())));
                properties.put(property.getApiName(), owlProperty);
                manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(owlProperty));
                var group = property.getStorageGroup();
                var domain = group == null || group.isBlank() || group.equals("main")
                        ? type : groupClass(factory, type, group);
                manager.addAxiom(ontology, factory.getOWLDataPropertyDomainAxiom(owlProperty, domain));
                manager.addAxiom(ontology, factory.getOWLDataPropertyRangeAxiom(owlProperty,
                        factory.getOWLDatatype(IRI.create(XSD + datatype(property.getDataType())))));
                annotate(ontology, owlProperty.getIRI(), factory.getRDFSLabel(), property.getDisplayName());
                annotate(ontology, owlProperty.getIRI(), factory.getRDFSComment(), property.getDescription());
                annotate(ontology, owlProperty.getIRI(),
                        factory.getOWLAnnotationProperty(IRI.create(VOCAB + "storageGroup")), property.getStorageGroup());
            }
            addInstances(ontology, object, type, properties);
        }
        for (var object : objects) {
            var metadata = object.getMetadata();
            var space = metadata.getOntologySpaceName();
            var parentName = metadata.getParentOntologyDisplayName();
            var type = classes.get(List.of(space, metadata.getDisplayName()));
            var parent = parentName == null ? null : classes.get(List.of(space, parentName));
            if (parent != null) {
                manager.addAxiom(ontology, factory.getOWLSubClassOfAxiom(type, parent));
            }
            for (var relation : orEmpty(object.getRelations())) {
                var from = classes.get(List.of(space, relation.getOntologyNameFrom()));
                var to = classes.get(List.of(space, relation.getOntologyNameTo()));
                var link = factory.getOWLObjectProperty(linkIri(space, relation.getOntologyNameFrom(),
                        relation.getOntologyNameTo(), relation.getApiName()));
                manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(link));
                annotate(ontology, link.getIRI(), factory.getRDFSLabel(), relation.getName());
                annotate(ontology, link.getIRI(), factory.getRDFSComment(), relation.getDescription());
                if (from != null) {
                    manager.addAxiom(ontology, factory.getOWLObjectPropertyDomainAxiom(link, from));
                }
                if (to != null) {
                    manager.addAxiom(ontology, factory.getOWLObjectPropertyRangeAxiom(link, to));
                }
            }
        }
        return ontology;
    }

    public OWLOntology encodeSpace(OntologySpaceCreateDTO space) throws Exception {
        var objects = orEmpty(space.getOntologies());
        var ontology = encode(objects);
        var manager = ontology.getOWLOntologyManager();
        var factory = manager.getOWLDataFactory();
        var config = OntologySpaceCreateDTO.builder().ontologySpace(space.getOntologySpace())
                .ontologyCategory(space.getOntologyCategory()).linkCategory(space.getLinkCategory())
                .links(space.getLinks()).functions(space.getFunctions())
                .actionCategory(space.getActionCategory()).actions(space.getActions())
                .schedulings(space.getSchedulings()).build();
        var payload = factory.getOWLAnnotationProperty(SPACE_PAYLOAD);
        manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(payload));
        annotate(ontology, SPACE_RESOURCE, payload, mapper.writeValueAsString(new SpacePayload(config,
                objects.stream().map(object -> objectIri(object).toString()).toList())));
        addSpaceLinks(ontology, space, objects);
        return ontology;
    }

    private void addSpaceLinks(OWLOntology ontology, OntologySpaceCreateDTO space,
                               List<OntologyCreateDTO> objects) throws Exception {
        var manager = ontology.getOWLOntologyManager();
        var factory = manager.getOWLDataFactory();
        var classes = new LinkedHashMap<String, OWLClass>();
        var instances = new LinkedHashMap<String, Map<String, OWLNamedIndividual>>();
        for (var object : objects) {
            var name = object.getMetadata().getDisplayName();
            var type = factory.getOWLClass(objectIri(object));
            classes.put(name, type);
            if (object.getInstances() == null) {
                continue;
            }
            var individuals = new LinkedHashMap<String, OWLNamedIndividual>();
            for (var node : orEmpty(object.getInstances().getNodes())) {
                individuals.put(String.valueOf(node.getPrimaryKey()), individual(factory, type, node.getPrimaryKey()));
            }
            instances.put(name, individuals);
        }
        for (var relation : orEmpty(space.getLinks())) {
            var fromName = relation.getOntologyNameFrom();
            var toName = relation.getOntologyNameTo();
            var link = factory.getOWLObjectProperty(linkIri(space.getOntologySpace().getDisplayName(),
                    fromName, toName, relation.getApiName()));
            manager.addAxiom(ontology, factory.getOWLDeclarationAxiom(link));
            annotate(ontology, link.getIRI(), factory.getRDFSLabel(), relation.getName());
            annotate(ontology, link.getIRI(), factory.getRDFSComment(), relation.getDescription());
            if (classes.containsKey(fromName)) {
                manager.addAxiom(ontology, factory.getOWLObjectPropertyDomainAxiom(link, classes.get(fromName)));
            }
            if (classes.containsKey(toName)) {
                manager.addAxiom(ontology, factory.getOWLObjectPropertyRangeAxiom(link, classes.get(toName)));
            }
            var sources = instances.getOrDefault(fromName, Map.of());
            var targets = instances.getOrDefault(toName, Map.of());
            for (var edge : orEmpty(relation.getEntityRelations())) {
                var from = edge.getEntityPrimaryKeyFrom() == null ? null : sources.get(edge.getEntityPrimaryKeyFrom());
                var to = edge.getEntityPrimaryKeyTo() == null ? null : targets.get(edge.getEntityPrimaryKeyTo());
                if (from != null && to != null) {
                    manager.addAxiom(ontology, factory.getOWLObjectPropertyAssertionAxiom(link, from, to));
                }
            }
        }
    }

    private record SpacePayload(OntologySpaceCreateDTO config, List<String> objectIris) {}

    private static IRI objectIri(OntologyCreateDTO object) {
        var metadata = object.getMetadata();
        return IRI.create(VOCAB + "class:" + segment(metadata.getOntologySpaceName()) + ":" + segment(metadata.getApiName()));
    }

    private static IRI linkIri(String space, String from, String to, String apiName) {
        return IRI.create(VOCAB + "link:" + segment(space) + ":" + segment(from) + ":" + segment(to) + ":" + segment(apiName));
    }

    private OWLNamedIndividual individual(OWLDataFactory factory, OWLClass type, Object primaryKey) throws Exception {
        return factory.getOWLNamedIndividual(IRI.create(type.getIRI() + ":instance:" + segment(mapper.writeValueAsString(primaryKey))));
    }

    private void addInstances(OWLOntology ontology, OntologyCreateDTO object, OWLClass type,
                              Map<String, OWLDataProperty> properties) throws Exception {
        if (object.getInstances() == null) {
            return;
        }
        var manager = ontology.getOWLOntologyManager();
        var factory = manager.getOWLDataFactory();
        for (var node : orEmpty(object.getInstances().getNodes())) {
            var individual = individual(factory, type, node.getPrimaryKey());
            manager.addAxiom(ontology, factory.getOWLClassAssertionAxiom(type, individual));
            annotate(ontology, individual.getIRI(), factory.getRDFSLabel(), node.getDisplayName());
            addValues(ontology, individual, node.getProperties(), properties);
            if (node.getRelatedTables() == null) {
                continue;
            }
            for (var group : node.getRelatedTables().entrySet()) {
                var link = factory.getOWLObjectProperty(IRI.create(type.getIRI() + ":group:" + segment(group.getKey())));
                var rowClass = groupClass(factory, type, group.getKey());
                manager.addAxiom(ontology, factory.getOWLObjectPropertyDomainAxiom(link, type));
                manager.addAxiom(ontology, factory.getOWLObjectPropertyRangeAxiom(link, rowClass));
                for (int index = 0; index < group.getValue().size(); index++) {
                    var row = factory.getOWLNamedIndividual(IRI.create(individual.getIRI() + ":" + segment(group.getKey()) + ":" + index));
                    manager.addAxiom(ontology, factory.getOWLObjectPropertyAssertionAxiom(link, individual, row));
                    addValues(ontology, row, group.getValue().get(index), properties);
                }
            }
        }
    }

    private static OWLClass groupClass(OWLDataFactory factory, OWLClass type, String group) {
        return factory.getOWLClass(IRI.create(type.getIRI() + ":row:" + segment(group)));
    }

    private void addValues(OWLOntology ontology, OWLNamedIndividual individual, Map<String, Object> values,
                           Map<String, OWLDataProperty> properties) throws Exception {
        if (values == null) {
            return;
        }
        var manager = ontology.getOWLOntologyManager();
        var factory = manager.getOWLDataFactory();
        for (var entry : values.entrySet()) {
            var property = properties.get(entry.getKey());
            var value = entry.getValue();
            if (property == null || value == null) {
                continue;
            }
            var range = ontology.dataPropertyRangeAxioms(property).findFirst().orElseThrow().getRange().asOWLDatatype();
            var text = value instanceof Map<?, ?> || value instanceof Iterable<?> || value.getClass().isArray()
                    ? mapper.writeValueAsString(value) : value.toString();
            manager.addAxiom(ontology, factory.getOWLDataPropertyAssertionAxiom(
                    property, individual, factory.getOWLLiteral(text, range)));
        }
    }

    public void write(OWLOntology ontology, OutputStream output) throws OWLOntologyStorageException {
        ontology.getOWLOntologyManager().saveOntology(ontology, new RDFXMLDocumentFormat(), output);
    }

    public List<OntologyCreateDTO> decode(MultipartFile file, Integer spaceId) {
        try {
            var ontology = load(file);
            if (readAnnotation(ontology, SPACE_RESOURCE, SPACE_PAYLOAD) != null) {
                throw badRequest("这是空间 OWL 文件，请通过空间导入接口上传");
            }
            var objects = new ArrayList<OntologyCreateDTO>();
            var classes = ontology.classesInSignature().filter(type -> !type.isBuiltIn())
                    .sorted(Comparator.comparing(type -> type.getIRI().toString())).toList();
            boolean foundry = ontology.annotationPropertiesInSignature()
                    .anyMatch(property -> property.getIRI().equals(OBJECT_PAYLOAD));
            for (var type : classes) {
                var object = readObject(ontology, type.getIRI());
                if (object != null) {
                    objects.add(object);
                }
            }
            if (foundry) {
                return objects;
            }
            if (spaceId == null) {
                throw badRequest("导入第三方 OWL 文件时必须指定目标空间");
            }
            return decodeSchema(ontology, classes);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw badRequest("无法读取 OWL 文件，请检查 RDF/XML 格式及对象定义");
        }
    }

    public OntologySpaceCreateDTO decodeSpace(MultipartFile file) {
        try {
            var ontology = load(file);
            var value = readAnnotation(ontology, SPACE_RESOURCE, SPACE_PAYLOAD);
            if (value == null) {
                throw badRequest("请上传通过 Foundry 空间导出接口生成的 OWL 文件");
            }
            var payload = mapper.readValue(value, SpacePayload.class);
            if (payload == null || payload.config() == null || payload.config().getOntologySpace() == null
                    || payload.objectIris() == null) {
                throw badRequest("OWL 文件包含不完整的 Foundry 空间定义");
            }
            var objects = new ArrayList<OntologyCreateDTO>();
            for (var iri : payload.objectIris()) {
                var object = readObject(ontology, IRI.create(iri));
                if (object == null) {
                    throw badRequest("OWL 文件缺少空间中引用的对象定义");
                }
                objects.add(object);
            }
            return payload.config().setOntologies(objects);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw badRequest("无法读取空间 OWL 文件，请检查 RDF/XML 格式及空间定义");
        }
    }

    private OWLOntology load(MultipartFile file) throws Exception {
        var bytes = file.getBytes();
        verifyXml(bytes);
        var manager = OWLManager.createOWLOntologyManager();
        manager.getIRIMappers().add(iri -> IRI.create("urn:aircas:foundry:blocked-import"));
        var source = new StreamDocumentSource(new ByteArrayInputStream(bytes),
                IRI.create(VOCAB + "upload"), new RDFXMLDocumentFormat(), null);
        var ontology = manager.loadOntologyFromOntologyDocument(source, new OWLOntologyLoaderConfiguration()
                .setMissingImportHandlingStrategy(MissingImportHandlingStrategy.SILENT)
                .setEntityExpansionLimit("1"));
        if (ontology.importsDeclarations().findAny().isPresent()) {
            throw badRequest("OWL 文件须自包含，不能引用外部本体");
        }
        return ontology;
    }

    private OntologyCreateDTO readObject(OWLOntology ontology, IRI iri) throws Exception {
        var annotation = readAnnotation(ontology, iri, OBJECT_PAYLOAD);
        if (annotation == null) {
            return null;
        }
        var object = mapper.readValue(annotation, OntologyCreateDTO.class);
        var metadata = object == null ? null : object.getMetadata();
        if (metadata == null || metadata.getApiName() == null || metadata.getApiName().isBlank()
                || metadata.getDisplayName() == null || metadata.getDisplayName().isBlank()
                || metadata.getGroupNames() == null) {
            throw badRequest("OWL 文件包含不完整的 Foundry 对象定义");
        }
        return object;
    }

    private List<OntologyCreateDTO> decodeSchema(OWLOntology ontology, List<OWLClass> classes) {
        if (classes.isEmpty()) {
            throw badRequest("OWL 文件中没有可导入的命名类");
        }
        var labels = new LinkedHashMap<OWLClass, String>();
        var factory = ontology.getOWLOntologyManager().getOWLDataFactory();
        for (var type : classes) {
            labels.put(type, label(ontology, type.getIRI()));
        }
        var result = new ArrayList<OntologyCreateDTO>();
        for (var type : classes) {
            var parents = ontology.subClassAxiomsForSubClass(type).map(OWLSubClassOfAxiom::getSuperClass)
                    .filter(parent -> !parent.isAnonymous() && labels.containsKey(parent.asOWLClass()))
                    .map(parent -> labels.get(parent.asOWLClass())).distinct().toList();
            if (parents.size() > 1) {
                throw badRequest("对象 " + labels.get(type) + " 包含多个父类，Foundry 对象仅支持单继承");
            }
            var properties = ontology.axioms(AxiomType.DATA_PROPERTY_DOMAIN)
                    .filter(axiom -> axiom.getDomain().equals(type))
                    .map(axiom -> axiom.getProperty().asOWLDataProperty()).distinct()
                    .map(property -> {
                        var range = ontology.dataPropertyRangeAxioms(property).map(OWLDataPropertyRangeAxiom::getRange)
                                .filter(OWLDataRange::isOWLDatatype).map(value -> value.asOWLDatatype().getIRI())
                                .findFirst().orElse(IRI.create(XSD + "string"));
                        return OntologyPropertyDTO.builder().apiName(apiName(property.getIRI()))
                                .displayName(label(ontology, property.getIRI())).dataType(platformType(range))
                                .description(readAnnotation(ontology, property.getIRI(), factory.getRDFSComment().getIRI()))
                                .isPrimaryKey(false).isTitleKey(false).build();
                    }).toList();
            var relations = new ArrayList<OntologyRelationDTO>();
            ontology.axioms(AxiomType.OBJECT_PROPERTY_DOMAIN)
                    .filter(axiom -> axiom.getDomain().equals(type) && !axiom.getProperty().isAnonymous())
                    .forEach(axiom -> {
                        var property = axiom.getProperty().asOWLObjectProperty();
                        ontology.objectPropertyRangeAxioms(property).map(OWLObjectPropertyRangeAxiom::getRange)
                                .filter(range -> !range.isAnonymous() && labels.containsKey(range.asOWLClass()))
                                .forEach(range -> relations.add(OntologyRelationDTO.builder()
                                        .apiName(apiName(property.getIRI())).name(label(ontology, property.getIRI()))
                                        .ontologyNameFrom(labels.get(type)).ontologyNameTo(labels.get(range.asOWLClass()))
                                        .type(OntologyLinkTypeEnum.OTHER).build()));
                    });
            result.add(OntologyCreateDTO.builder().metadata(OntologyMetaDataDTO.builder()
                            .apiName(apiName(type.getIRI())).displayName(labels.get(type)).groupNames(Set.of())
                            .description(readAnnotation(ontology, type.getIRI(), factory.getRDFSComment().getIRI()))
                            .parentOntologyDisplayName(parents.isEmpty() ? null : parents.getFirst()).build())
                    .properties(properties).relations(relations).build());
        }
        return result;
    }

    private static void verifyXml(byte[] bytes) throws Exception {
        var factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        var reader = factory.createXMLStreamReader(new ByteArrayInputStream(bytes));
        try {
            while (reader.hasNext()) {
                if (reader.next() == XMLStreamConstants.DTD) {
                    throw badRequest("OWL 文件不能包含 DTD");
                }
            }
        } finally {
            reader.close();
        }
    }

    private static String label(OWLOntology ontology, IRI subject) {
        var text = readAnnotation(ontology, subject,
                ontology.getOWLOntologyManager().getOWLDataFactory().getRDFSLabel().getIRI());
        return text == null || text.isBlank() ? subject.getShortForm() : text;
    }

    private static String readAnnotation(OWLOntology ontology, IRI subject, IRI property) {
        var values = ontology.annotationAssertionAxioms(subject)
                .filter(axiom -> axiom.getProperty().getIRI().equals(property))
                .flatMap(axiom -> axiom.getValue().asLiteral().stream())
                .map(OWLLiteral::getLiteral).sorted().toList();
        if ((property.equals(OBJECT_PAYLOAD) || property.equals(SPACE_PAYLOAD)) && values.size() > 1) {
            throw badRequest("OWL 中同一个资源包含多个 Foundry 定义");
        }
        return values.isEmpty() ? null : values.getFirst();
    }

    private static void annotate(OWLOntology ontology, IRI subject, OWLAnnotationProperty property, String text) {
        if (text == null) {
            return;
        }
        var manager = ontology.getOWLOntologyManager();
        var factory = manager.getOWLDataFactory();
        manager.addAxiom(ontology, factory.getOWLAnnotationAssertionAxiom(property, subject, factory.getOWLLiteral(text)));
    }

    private static String datatype(OntologyDataTypeEnum value) {
        if (value == null) {
            return "string";
        }
        return switch (value) {
            case Bool -> "boolean";
            case Int -> "int";
            case Long -> "long";
            case Short -> "short";
            case Byte -> "byte";
            case Float -> "float";
            case Double -> "double";
            case Decimal -> "decimal";
            default -> "string";
        };
    }

    private static OntologyDataTypeEnum platformType(IRI range) {
        if (!range.toString().startsWith(XSD)) {
            return OntologyDataTypeEnum.String;
        }
        return switch (range.getShortForm()) {
            case "boolean" -> OntologyDataTypeEnum.Bool;
            case "int" -> OntologyDataTypeEnum.Int;
            case "integer", "long" -> OntologyDataTypeEnum.Long;
            case "short" -> OntologyDataTypeEnum.Short;
            case "float" -> OntologyDataTypeEnum.Float;
            case "double" -> OntologyDataTypeEnum.Double;
            case "decimal" -> OntologyDataTypeEnum.Decimal;
            case "date" -> OntologyDataTypeEnum.Date;
            case "dateTime", "dateTimeStamp" -> OntologyDataTypeEnum.Timestamp;
            default -> OntologyDataTypeEnum.String;
        };
    }

    private static String segment(String value) {
        return value == null ? "" : Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String apiName(IRI iri) {
        var name = iri.getShortForm().replaceAll("[^A-Za-z0-9_]", "_");
        if (name.isEmpty() || !Character.isLetter(name.charAt(0))) {
            return "owl_" + Integer.toUnsignedString(iri.toString().hashCode(), 36);
        }
        return name;
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static BusinessException badRequest(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
