package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.converter.DataConverter;
import com.aircas.ptr.foundry.ontology.model.dto.EntityDatasourceColumnDTO;
import com.aircas.ptr.foundry.ontology.model.dto.EntityDatasourceDTO;
import com.aircas.ptr.foundry.ontology.model.dto.EntityDatasourceSchemaChangeEventDTO;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.DatasourceEventTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.MetadataValueTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.*;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.aircas.ptr.foundry.ontology.mq.producer.RabbitMQProducer;
import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.TableFieldMappingMapper;
import com.aircas.ptr.foundry.ontology.repository.datalakeMapper.TableMetadataMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.*;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.OntologyPropertyService;
import com.aircas.ptr.foundry.ontology.service.PropertyCategoryService;
import com.aircas.ptr.foundry.ontology.service.PropertyMetadataSchemaService;
import com.aircas.ptr.foundry.ontology.utils.PrimaryKeyDdl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.jsonldjava.shaded.com.google.common.collect.Sets;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OntologyPropertyServiceImpl extends ServiceImpl<OntologyPropertyMapper, OntologyProperty> implements OntologyPropertyService {

    /** 主存储分组名称，与 getStorageGroup、实体侧落库取值一致。 */
    private static final String MAIN_STORAGE_GROUP = "main";

    /** 行为属性引用列存逗号分隔的属性id，两端补分隔符后整段匹配，避免前缀/子串误命中 */
    private static final String PROPERTY_IDENTIFIER_CONTAINS =
            "strpos(',' || coalesce(property_unique_identifier, '') || ',', concat(',', {0}, ',')) > 0";

    private final TableMetadataMapper tableMetadataMapper;

    private final TableFieldMappingMapper tableFieldMappingMapper;

    private final EntityService entityService;

    private final OntologyActionMappingInMapper mappingInMapper;

    private final OntologyActionMapper actionMapper;

    private final OntologyMetaMapper metaMapper;

    private final OntologySpaceMapper spaceMapper;

    private final PropertyCategoryService propertyCategoryService;

    private final PropertyMetadataSchemaService propertyMetadataSchemaService;

    private final RabbitMQProducer producer;

    @Value("${rabbitmq.routing-key}")
    private String routingKey;

    private ObjectMapper jsonMapper = new ObjectMapper();


    @Override
    @Transactional(value = "mainTransactionManager")
    public void updateProperty(OntologyPropertyUpdateParam param) {
        //check property existence
        var uniqIdentifier = param.getUniqueIdentifier();
        var originalProperty = getOne(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getUniqueIdentifier, uniqIdentifier));
        PreconditionUtils.checkArgument(originalProperty != null, "属性不存在", HttpStatus.BAD_REQUEST);
        //get ontology apiName
        var apiName = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getUniqueIdentifier, originalProperty.getOntologyUniqueIdentifier())).getApiName();
        PreconditionUtils.checkArgument(!StringUtils.equals(apiName, param.getStorageGroup()), "属性存储分组名称不能和对象apiName相同", HttpStatus.BAD_REQUEST);

        var otherProps = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, originalProperty.getOntologyUniqueIdentifier()))
                .stream().filter(v -> !v.getUniqueIdentifier().equals(param.getUniqueIdentifier())).collect(Collectors.toList());
        var newApiName = StringUtils.isBlank(param.getApiName())
                ? originalProperty.getApiName() : param.getApiName();
        checkApiName(otherProps, newApiName);
        //check columnName
        checkDatasourceColumnName(otherProps, param.getDatasource());
        //check titleKey
        if (param.getIsTitleKey()) {
            checkTitleKey(otherProps);
        }
        //check primaryKey
        if (param.getIsPrimaryKey()) {
            checkPrimaryKey(originalProperty.getOntologyUniqueIdentifier(), otherProps, param.getDataType(), param.getDatasource());
        }
        //check categoryId
        if (param.getCategoryId() != null) {
            var category = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
                    .eq(PropertyCategory::getId, param.getCategoryId())
                    .eq(PropertyCategory::getOntologyUniqueIdentifier, originalProperty.getOntologyUniqueIdentifier()));
            PreconditionUtils.checkNotNull(category, "无效的属性分类id", HttpStatus.BAD_REQUEST);
        }
        //check metadata schema 和元数据schema格式是否一致
        var schema = getMetadataSchema(originalProperty.getOntologyUniqueIdentifier());
        var metadata = DataConverter.normalizeMetadata(param.getMetadata(), jsonMapper);
        validateMetadataIfPossible(metadata, schema);
        var titleKeyChanged = isTitleKeyChanged(originalProperty, param);
        //update property
        updateById(originalProperty.setDatasourceColumnName(param.getDatasource() != null ? param.getDatasource().getDatasourceColumnName() : null)
                .setDatasourceId(param.getDatasource() != null ? param.getDatasource().getDatasourceId() : null)
                .setDescription(param.getDescription())
                .setDisplayName(param.getDisplayName())
                .setApiName(newApiName)
                .setPropertyType(param.getDataType())
                .setIsTitleKey(param.getIsTitleKey() ? 1 : 0)
                .setIsPrimaryKey(param.getIsPrimaryKey() ? 1 : 0)
                .setDefaultValue(param.getDefaultValue())
                .setStorageGroup(param.getStorageGroup())
                .setPropertyCategoryId(param.getCategoryId())
                .setMetadata(metadata));
        // updateById 默认忽略 null 字段，元数据置空须显式 set，否则 schema 赋值锁永远解不开
        if (metadata == null) {
            update(new LambdaUpdateWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getUniqueIdentifier, uniqIdentifier)
                    .set(OntologyProperty::getMetadata, null));
        }
        //update arangodb node
        buildEntityNodes(originalProperty.getOntologyUniqueIdentifier(), titleKeyChanged);
    }

    @Override
    @Transactional(value = "chainedTransactionManager")
    public void batchUpdateProperties(OntologyPropertyBatchUpdateParam param) {
        batchUpdateProperties(param, null);
    }

    @Override
    @Transactional(value = "chainedTransactionManager")
    public void batchUpdateProperties(OntologyPropertyBatchUpdateParam param, String ontologyUniqueIdentifier) {
        var params = param.getProperties() == null ? List.<OntologyPropertyUpdateParam>of() : param.getProperties();
        var relations = param.getStorageGroupRelations();
        //参数校验
        //属性id是否有效
        var updateUniqIds = params.stream().map(v -> v.getUniqueIdentifier()).collect(Collectors.toList());
        List<OntologyProperty> updateProperties;
        String ontologyId;
        if (updateUniqIds.isEmpty()) {
            //properties 为空：只保存子存储分组关联，对象由入参指定
            updateProperties = List.of();
            PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyUniqueIdentifier),
                    "properties 为空时必须传入 ontologyUniqueIdentifier", HttpStatus.BAD_REQUEST);
            ontologyId = ontologyUniqueIdentifier;
        } else {
            updateProperties = list(new LambdaQueryWrapper<OntologyProperty>().in(OntologyProperty::getUniqueIdentifier, updateUniqIds));
            PreconditionUtils.checkArgument(updateUniqIds.size() == updateProperties.size(), "属性不存在", HttpStatus.BAD_REQUEST);
            ///主键，标题健，数据源校验
            ontologyId = updateProperties.get(0).getOntologyUniqueIdentifier();
            PreconditionUtils.checkArgument(updateProperties.stream().allMatch(p -> ontologyId.equals(p.getOntologyUniqueIdentifier())),
                    "批量更新的属性必须属于同一个对象", HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(StringUtils.isBlank(ontologyUniqueIdentifier) || ontologyUniqueIdentifier.equals(ontologyId),
                    "ontologyUniqueIdentifier 与属性所属对象不一致", HttpStatus.BAD_REQUEST);
        }
        //get ontology apiName
        var ontologyMeta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getUniqueIdentifier, ontologyId));
        PreconditionUtils.checkNotNull(ontologyMeta, "对象不存在:" + ontologyId, HttpStatus.BAD_REQUEST);
        var apiName = ontologyMeta.getApiName();
        var otherProps = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyId)
                .notIn(!updateUniqIds.isEmpty(), OntologyProperty::getUniqueIdentifier, updateUniqIds));
        var datasourceSet = Sets.newHashSet();
        var hasTitleKey = false;
        var hasPrimaryKey = false;
        var updatePropMap = updateProperties.stream().collect(Collectors.toMap(v -> v.getUniqueIdentifier(), v -> v));
        var updateApiNames = Sets.newTreeSet(String.CASE_INSENSITIVE_ORDER);
        //获取属性元数据schema
        var schema = getMetadataSchema(ontologyId);
        //get all categoryIds
        var categoryIds = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>()
                        .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyId))
                .stream().map(PropertyCategory::getId).collect(Collectors.toSet());
        var titleKeyChanged = false;
        var clearMetadataIds = Lists.<String>newArrayList();

        for (OntologyPropertyUpdateParam p : params) {
            //check storage group
            PreconditionUtils.checkArgument(!StringUtils.equals(apiName, p.getStorageGroup()), "属性存储分组名称不能和对象apiName相同", HttpStatus.BAD_REQUEST);
            //check datasource columnName conflict
            if (p.getDatasource() != null) {
                var datasource = p.getDatasource();
                var dsKey = datasource.getDatasourceId() + datasource.getDatasourceColumnName();
                if (datasourceSet.contains(dsKey)) {
                    throw new BusinessException("属性数据源冲突：" + datasource.getDatasourceId() + ":" + datasource.getDatasourceColumnName(), HttpStatus.BAD_REQUEST);
                }
                datasourceSet.add(dsKey);
                validateDatasourceColumnType(ontologyId, p.getDisplayName(), p.getUniqueIdentifier(),
                        p.getDataType(), datasource);
            }
            checkDatasourceColumnName(otherProps, p.getDatasource());
            //check titleKey
            if (p.getIsTitleKey()) {
                PreconditionUtils.checkArgument(!hasTitleKey, "属性存在多个名称健", HttpStatus.BAD_REQUEST);
                hasTitleKey = true;
                checkTitleKey(otherProps);
            }
            //check primaryKey
            if (p.getIsPrimaryKey()) {
                PreconditionUtils.checkArgument(!hasPrimaryKey, "属性存在多个主键", HttpStatus.BAD_REQUEST);
                hasPrimaryKey = true;
                checkPrimaryKey(ontologyId, otherProps, p.getDataType(), p.getDatasource());
            }
            //check categoryId
            if (p.getCategoryId() != null) {
                PreconditionUtils.checkArgument(categoryIds.contains(p.getCategoryId()), "无效的分类id", HttpStatus.BAD_REQUEST);
            }
            //check metadata schema 和元数据schema格式是否一致
            var metadata = DataConverter.normalizeMetadata(p.getMetadata(), jsonMapper);
            validateMetadataIfPossible(metadata, schema);
            if (metadata == null) {
                clearMetadataIds.add(p.getUniqueIdentifier());
            }
            var prop = updatePropMap.get(p.getUniqueIdentifier());
            var newApiName = StringUtils.isBlank(p.getApiName()) ? prop.getApiName() : p.getApiName();
            PreconditionUtils.checkArgument(updateApiNames.add(newApiName),
                    "属性apiName冲突：" + newApiName, HttpStatus.BAD_REQUEST);
            checkApiName(otherProps, newApiName);
            if (isTitleKeyChanged(prop, p)) {
                titleKeyChanged = true;
            }
            prop.setPropertyType(p.getDataType())
                    .setDefaultValue(p.getDefaultValue())
                    .setIsTitleKey(p.getIsTitleKey() ? 1 : 0)
                    .setIsPrimaryKey(p.getIsPrimaryKey() ? 1 : 0)
                    .setDescription(p.getDescription())
                    .setDisplayName(p.getDisplayName())
                    .setApiName(newApiName)
                    .setDatasourceId(p.getDatasource() != null ? p.getDatasource().getDatasourceId() : "")
                    .setDatasourceColumnName(p.getDatasource() != null ? p.getDatasource().getDatasourceColumnName() : "")
                    .setDatasourceSchema(p.getDatasource() != null ? p.getDatasource().getSchemaName() : null)
                    .setStorageGroup(p.getStorageGroup())
                    .setPropertyCategoryId(p.getCategoryId())
                    .setMetadata(metadata);
        }
        syncTableFieldMappings(ontologyId, updateProperties, otherProps, relations == null ? List.of() : relations);
        //batch update
        if (CollectionUtils.isNotEmpty(updateProperties)) {
            updateBatchById(updateProperties);
        }
        // updateBatchById 默认忽略 null 字段，元数据置空须显式 set
        if (!clearMetadataIds.isEmpty()) {
            update(new LambdaUpdateWrapper<OntologyProperty>()
                    .in(OntologyProperty::getUniqueIdentifier, clearMetadataIds)
                    .set(OntologyProperty::getMetadata, null));
        }
        //update arangodb node
        if (CollectionUtils.isNotEmpty(updateProperties)) {
            buildEntityNodes(ontologyId, titleKeyChanged);
        }
    }

    /**
     * 数据源绑定时校验平台属性类型与数据湖物理列类型兼容，避免绑定成功后读写转换失败。
     * 数据湖的列类型来自 PostgreSQL format_type，例如 character varying、text、date 和
     * timestamp without time zone。
     */
    private void validateDatasourceColumnType(String ontologyId, String propertyDisplayName,
                                              String propertyUniqueIdentifier, OntologyDataTypeEnum propertyType,
                                              PropertyDatasourceParam datasource) {
        if (datasource == null || StringUtils.isBlank(datasource.getDatasourceId())
                || StringUtils.isBlank(datasource.getDatasourceColumnName())) {
            return;
        }
        var schemaName = resolveSchemaName(ontologyId);
        var columns = tableMetadataMapper.queryColumnMetadata(schemaName, datasource.getDatasourceId());
        var column = columns.stream()
                .filter(c -> datasource.getDatasourceColumnName().equalsIgnoreCase(c.getColumnName()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "数据源列不存在：" + schemaName + "." + datasource.getDatasourceId() + "."
                                + datasource.getDatasourceColumnName(), HttpStatus.BAD_REQUEST));
        var actual = normalizePhysicalType(column.getType());
        var expected = compatiblePhysicalTypes(propertyType);
        PreconditionUtils.checkArgument(expected.contains(actual),
                "属性类型与数据源列类型不兼容：属性「" + propertyDisplayName + "」（" + propertyUniqueIdentifier
                        + "）的属性类型为" + propertyType + "，数据源列"
                        + datasource.getDatasourceId() + "." + datasource.getDatasourceColumnName()
                        + "类型为" + column.getType() + "，允许类型为" + expected, HttpStatus.BAD_REQUEST);
    }

    private String normalizePhysicalType(String type) {
        return StringUtils.lowerCase(StringUtils.trimToEmpty(type))
                .replaceAll("\s+", " ");
    }

    private Set<String> compatiblePhysicalTypes(OntologyDataTypeEnum type) {
        return switch (type) {
            case Bool -> Set.of("boolean");
            case Int -> Set.of("smallint", "integer");
            case Long -> Set.of("bigint");
            case Float -> Set.of("real");
            case Double -> Set.of("double precision");
            case Decimal -> Set.of("numeric", "decimal");
            case String, MediaReference, Attachment, Geohash -> Set.of("text", "character varying");
            case Date -> Set.of("date");
            case Timestamp -> Set.of("timestamp without time zone");
            case Byte -> Set.of("bytea");
            default -> Set.of();
        };
    }

    private void syncTableFieldMappings(String ontologyId, List<OntologyProperty> updateProperties,
                                        List<OntologyProperty> otherProps,
                                        List<OntologyPropertyBatchUpdateParam.StorageGroupRelation> relations) {
        List<OntologyProperty> allProps = Lists.newArrayList(updateProperties);
        allProps.addAll(otherProps);
        Map<String, String> childTables = new LinkedHashMap<>();
        var primaryKey = allProps.stream().filter(p -> Integer.valueOf(1).equals(p.getIsPrimaryKey())).findFirst();
        String mainTable = primaryKey.map(OntologyProperty::getDatasourceId).orElse("");
        for (var property : allProps) {
            String group = defaultStorageGroup(property.getStorageGroup());
            String table = property.getDatasourceId();
            if (StringUtils.isBlank(table)) {
                continue;
            }
            if (MAIN_STORAGE_GROUP.equals(group)) {
                PreconditionUtils.checkArgument(StringUtils.equals(table, mainTable),
                        "主存储分组必须绑定主键所在的数据源表", HttpStatus.BAD_REQUEST);
                continue;
            }
            PreconditionUtils.checkArgument(!StringUtils.equals(table, mainTable),
                    "子存储分组" + group + "不能绑定主表" + table, HttpStatus.BAD_REQUEST);
            String previous = childTables.putIfAbsent(group, table);
            PreconditionUtils.checkArgument(previous == null || previous.equals(table),
                    "存储分组" + group + "必须绑定同一张子表", HttpStatus.BAD_REQUEST);
        }
        Map<String, String> relationColumns = new LinkedHashMap<>();
        for (var relation : relations) {
            PreconditionUtils.checkArgument(relation != null && StringUtils.isNotBlank(relation.getChildColumnName())
                            && childTables.containsKey(relation.getStorageGroup()),
                    "storageGroupRelations 必须指定已绑定子表的存储分组及其关联列", HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(relationColumns.putIfAbsent(relation.getStorageGroup(), relation.getChildColumnName()) == null,
                    "存储分组" + relation.getStorageGroup() + "重复指定关联列", HttpStatus.BAD_REQUEST);
        }
        if (childTables.isEmpty()) {
            return;
        }
        PreconditionUtils.checkArgument(primaryKey.isPresent()
                        && MAIN_STORAGE_GROUP.equals(defaultStorageGroup(primaryKey.get().getStorageGroup()))
                        && StringUtils.isNotBlank(mainTable),
                "主存储分组必须有已绑定数据源的主键", HttpStatus.BAD_REQUEST);
        var pk = primaryKey.get();
        String mainColumn = StringUtils.defaultIfEmpty(pk.getDatasourceColumnName(), pk.getApiName());
        String schemaName = resolveSchemaName(ontologyId);
        for (var property : allProps) {
            PreconditionUtils.checkArgument(StringUtils.isBlank(property.getDatasourceId())
                            || StringUtils.isBlank(property.getDatasourceSchema())
                            || schemaName.equals(property.getDatasourceSchema()),
                    "存储分组数据源必须位于对象所在的 schema：" + schemaName, HttpStatus.BAD_REQUEST);
        }
        checkPrimaryKeyDatasourceColumn(schemaName, pk.getPropertyType(),
                new PropertyDatasourceParam().setDatasourceId(mainTable).setDatasourceColumnName(mainColumn));
        Map<String, String> tableRelations = new LinkedHashMap<>();
        childTables.forEach((group, table) -> {
            String column = relationColumns.get(group);
            PreconditionUtils.checkArgument(column != null,
                    "请在 storageGroupRelations 中指定存储分组" + group + "的关联列", HttpStatus.BAD_REQUEST);
            String previous = tableRelations.putIfAbsent(table, column);
            PreconditionUtils.checkArgument(previous == null || previous.equals(column),
                    "子表" + table + "只能配置一个关联列", HttpStatus.BAD_REQUEST);
        });
        tableRelations.forEach((table, column) -> {
            var columns = tableMetadataMapper.queryColumnMetadata(schemaName, table);
            PreconditionUtils.checkArgument(columns.stream().anyMatch(c -> Boolean.TRUE.equals(c.getIsPrimaryKey())),
                    "子表" + table + "必须有主键", HttpStatus.BAD_REQUEST);
            var childColumn = columns.stream().filter(c -> column.equals(c.getColumnName())).findFirst();
            PreconditionUtils.checkArgument(childColumn.isPresent(),
                    "子表关联列不存在：" + table + "." + column, HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(PrimaryKeyDdl.isTypeMatched(pk.getPropertyType(), childColumn.get().getType()),
                    "子表关联列与主键类型不兼容：" + table + "." + column, HttpStatus.BAD_REQUEST);
            tableFieldMappingMapper.upsertMapping(schemaName, TableFieldMapping.builder()
                    .sourceTableName(mainTable)
                    .sourceColumnName(mainColumn)
                    .targetTableName(table)
                    .targetColumnName(column)
                    .build());
        });
    }

    @Override
    @Transactional(value = "mainTransactionManager")
    public void batchCreateProperties(List<OntologyPropertyCreateParam> params) {
        if (CollectionUtils.isEmpty(params)) {
            return;
        }
        //参数校验
        var ontologyId = params.get(0).getOntologyIdentifier();
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(ontologyId),
                "批量新增属性必须传入 properties[0].ontologyIdentifier，更新已有属性请使用 PUT /ontology/property/batch",
                HttpStatus.BAD_REQUEST);
        //get ontology apiName
        var ontologyMeta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getUniqueIdentifier, ontologyId));
        PreconditionUtils.checkNotNull(ontologyMeta, "对象不存在:" + ontologyId, HttpStatus.BAD_REQUEST);
        var apiName = ontologyMeta.getApiName();

        var properties = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyId));

        var apiNameSet = Sets.newTreeSet(String.CASE_INSENSITIVE_ORDER);
        var datasourceSet = Sets.newHashSet();
        var hasTitleKey = false;
        var hasPrimaryKey = false;
        List<OntologyProperty> propertyList = Lists.newArrayList();

        var schema = getMetadataSchema(ontologyId);

        //get all categoryIds
        var categoryIds = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>()
                        .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyId))
                .stream().map(PropertyCategory::getId).collect(Collectors.toSet());

        for (var p : params) {
            // check storage group
            PreconditionUtils.checkArgument(!StringUtils.equals(apiName, p.getStorageGroup()), "属性存储分组名称不能和对象apiName相同", HttpStatus.BAD_REQUEST);
            //check api name conflict
            if (apiNameSet.contains(p.getApiName())) {
                throw new BusinessException("属性apiName冲突：" + p.getApiName(), HttpStatus.BAD_REQUEST);
            } else {
                apiNameSet.add(p.getApiName());
            }
            checkApiName(properties, p.getApiName());
            //check datasource conflict
            if (p.getDatasource() != null) {
                var datasource = p.getDatasource();
                if (datasourceSet.contains(datasource.getDatasourceId() + datasource.getDatasourceColumnName())) {
                    throw new BusinessException("属性数据源冲突：" + datasource.getDatasourceId() + ":" + datasource.getDatasourceColumnName(), HttpStatus.BAD_REQUEST);
                } else {
                    apiNameSet.add(datasource.getDatasourceId() + datasource.getDatasourceColumnName());
                }
            }
            checkDatasourceColumnName(properties, p.getDatasource());
            //check titleKey
            if (p.getIsTitleKey()) {
                PreconditionUtils.checkArgument(!hasTitleKey, "属性存在多个名称健", HttpStatus.BAD_REQUEST);
                hasTitleKey = true;
                checkTitleKey(properties);
            }
            //check primaryKey
            if (p.getIsPrimaryKey()) {
                PreconditionUtils.checkArgument(!hasPrimaryKey, "属性存在多个主键", HttpStatus.BAD_REQUEST);
                hasPrimaryKey = true;
                checkPrimaryKey(ontologyId, properties, p.getDataType(), p.getDatasource());
            }
            //check categoryId
            if (p.getCategoryId() != null) {
                PreconditionUtils.checkArgument(categoryIds.contains(p.getCategoryId()), "无效的分类id", HttpStatus.BAD_REQUEST);
            }
            //check metadata schema 和元数据schema格式是否一致
            var metadata = DataConverter.normalizeMetadata(p.getMetadata(), jsonMapper);
            validateMetadataIfPossible(metadata, schema);
            propertyList.add(DataConverter.convert(p).setMetadata(metadata));
        }
        //更新数据
        saveBatch(propertyList);
        //更新节点
        buildEntityNodes(ontologyId, hasTitleKey);
    }

    @Override
    @Transactional(value = "mainTransactionManager")
    public void deleteProperty(String propertyUniqueIdentifier) {
        var property = getOne(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getUniqueIdentifier, propertyUniqueIdentifier));
        PreconditionUtils.checkArgument(property != null, "无效的属性id", HttpStatus.BAD_REQUEST);
        //主键+标题健不能删除
        PreconditionUtils.checkArgument(property.getIsPrimaryKey() == 0 && property.getIsTitleKey() == 0, "主键和标题健不能删除", HttpStatus.FORBIDDEN);
        //被行为使用到的属性不能删除
        var mappingList = mappingInMapper.selectList(new LambdaQueryWrapper<OntologyActionMappingIn>().eq(OntologyActionMappingIn::getPropertyUniqueIdentifier, propertyUniqueIdentifier));
        PreconditionUtils.checkArgument(CollectionUtils.isEmpty(mappingList), "该属性被对象行为用到", HttpStatus.FORBIDDEN);
        // 创建/编辑行为时汇总的属性引用：List 来源、基础函数字段、行为树黑板这些不落在绑定行上的引用
        var actionUsage = actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
                .apply(PROPERTY_IDENTIFIER_CONTAINS, propertyUniqueIdentifier));
        PreconditionUtils.checkArgument(actionUsage == 0, "该属性被对象行为用到", HttpStatus.FORBIDDEN);
        // 存量行为的 List 来源属性没有汇总到行为列，仍存在 source_config 的 JSON 数组里
        var legacyListUsage = mappingInMapper.selectCount(new LambdaQueryWrapper<OntologyActionMappingIn>()
                .eq(OntologyActionMappingIn::getSourceType, ActionParamSourceEnum.LIST)
                .like(OntologyActionMappingIn::getSourceConfig, propertyUniqueIdentifier));
        PreconditionUtils.checkArgument(legacyListUsage == 0, "该属性被对象行为用到", HttpStatus.FORBIDDEN);
        //delete
        remove(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getUniqueIdentifier, propertyUniqueIdentifier));
    }

    @Override
    @Transactional(value = "mainTransactionManager")
    public void createProperty(OntologyPropertyCreateParam param) {
        //参数校验
        var ontologyId = param.getOntologyIdentifier();
        var properties = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyId));
        //get ontology apiName
        var ontologyMeta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getUniqueIdentifier, ontologyId));
        PreconditionUtils.checkNotNull(ontologyMeta, "对象不存在:" + ontologyId, HttpStatus.BAD_REQUEST);
        var apiName = ontologyMeta.getApiName();
        // check storage group
        PreconditionUtils.checkArgument(!StringUtils.equals(apiName, param.getStorageGroup()), "属性存储分组名称不能和对象apiName相同", HttpStatus.BAD_REQUEST);
        //check apiName
        checkApiName(properties, param.getApiName());
        //check columnName
        checkDatasourceColumnName(properties, param.getDatasource());
        //check titleKey
        if (param.getIsTitleKey()) {
            checkTitleKey(properties);
        }
        //check primaryKey
        if (param.getIsPrimaryKey()) {
            checkPrimaryKey(ontologyId, properties, param.getDataType(), param.getDatasource());
        }
        //check categoryId
        if (param.getCategoryId() != null) {
            var category = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
                    .eq(PropertyCategory::getId, param.getCategoryId())
                    .eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier()));
            PreconditionUtils.checkNotNull(category, "无效的属性分类id", HttpStatus.BAD_REQUEST);
        }
        //check metadata schema 和元数据schema格式是否一致
        var schema = getMetadataSchema(param.getOntologyIdentifier());
        var metadata = DataConverter.normalizeMetadata(param.getMetadata(), jsonMapper);
        validateMetadataIfPossible(metadata, schema);
        //create property
        save(DataConverter.convert(param).setMetadata(metadata));
        //create arangodb node by primary key
        buildEntityNodes(param.getOntologyIdentifier(), param.getIsTitleKey());
    }


    @Override
    public List<OntologyPropertyDetailVO> getPropertyDetailByOntologyId(String ontologyUniqueIdentifier) {
        //get schema name
        var schemaName = resolveSchemaName(ontologyUniqueIdentifier);
        var props = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));
        var tableMap = tableMetadataMapper.listTables(schemaName, null).stream().collect(Collectors.toMap(v -> v.getTableName(), v -> v.getDescription() != null ? v.getDescription() : ""));

        return props.stream().map(v -> DataConverter.convert(v).setDatasourceDescription(tableMap.get(v.getDatasourceId())))
                .sorted(propertyStorageOrder(OntologyPropertyDetailVO::getStorageGroup, OntologyPropertyDetailVO::getApiName))
                .collect(Collectors.toList());
    }

    @Override
    public List<OntologyPropertyInfoVO> getPropertyInfoByOntologyId(String ontologyUniqueIdentifier) {
        var props = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                .orderByAsc(OntologyProperty::getId));
        return props.stream().map(DataConverter::convertToPropertyInfoVO).collect(Collectors.toList());
    }

    @Override
    public List<OntologyPropertyInfoVO> getByCategoryId(Integer spaceId, Integer categoryId) {
        log.info("[getByCategoryId] received categoryId={}", categoryId);
        var ontologyIdentifiers = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getOntologySpaceId, spaceId))
                .stream()
                .map(OntologyMeta::getUniqueIdentifier)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.toList());
        if (ontologyIdentifiers.isEmpty()) {
            return Lists.newArrayList();
        }
        var queryWrapper = new LambdaQueryWrapper<OntologyProperty>();
        queryWrapper.in(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifiers);
        if (categoryId != null) {
            queryWrapper.eq(OntologyProperty::getPropertyCategoryId, categoryId);
        }
        queryWrapper.orderByAsc(OntologyProperty::getId);
        var propList = list(queryWrapper);
        log.info("[getByCategoryId] categoryId={}, matched size={}", categoryId, propList.size());
        return propList.stream()
                .map(DataConverter::convertToPropertyInfoVO)
                .collect(Collectors.toList());
    }


    @Override
    public OntologyPropertyDetailVO getPropertyDetailById(String uniqueIdentifier) {
        var prop = getOne(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getUniqueIdentifier, uniqueIdentifier));
        PreconditionUtils.checkArgument(prop != null, "属性不存在：" + uniqueIdentifier, HttpStatus.BAD_REQUEST);
        return DataConverter.convert(prop);
    }

    @Override
    public List<OntologyPropertyDetailVO> getPropertiesDetailById(List<String> uniqueIdentifiers) {
        var prop = list(new LambdaQueryWrapper<OntologyProperty>().in(OntologyProperty::getUniqueIdentifier, uniqueIdentifiers));
        return prop.stream().map(DataConverter::convert).collect(Collectors.toList());
    }

    @Override
    public List<OntologyPropertyVisibilityVO> getPropertyVisibility(String ontologyUniqueIdentifier) {
        var properties = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));
        var pk = properties.stream().filter(v -> v.getIsPrimaryKey() == 1).findFirst();
        if (pk.isPresent() && StringUtils.isNotEmpty(pk.get().getDatasourceColumnName())) {
            return properties.stream().filter(v -> StringUtils.equals(v.getDatasourceId(), pk.get().getDatasourceId()))
                    .map(v -> OntologyPropertyVisibilityVO.builder()
                            .visibility(v.getVisibility())
                            .propertyApiName(v.getApiName())
                            .propertyDisplayName(v.getDisplayName())
                            .build())
                    .collect(Collectors.toList());
        }
        return Lists.newArrayList();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void updatePropertyVisibility(OntologyPropertyVisibilityUpdateParam param) {
        var propMap = param.getPropertyVisibility().stream().collect(Collectors.toMap(v -> v.getPropertyApiName(), v -> v.getVisibility()));
        var properties = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .in(OntologyProperty::getApiName, propMap.keySet()));

        properties.stream().forEach(v -> {
            var visibility = propMap.get(v.getApiName());
            //主键和标题键不能设置为不可见
            if (visibility == 0 && (v.getIsPrimaryKey() == 1 || v.getIsTitleKey() == 1)) {
                throw new BusinessException("主键和标题键不能设置为不可见");
            }
            v.setVisibility(visibility);
        });
        updateBatchById(properties);
    }


    /**
     * 针对在途对象实体表数据通知数据组织层构建数据管道
     *
     * @param ontologyIdentifier
     */
    @Override
    public void notifyBuildPipeline(String ontologyIdentifier) {
        // 获取schemeName
        var schemaName = resolveSchemaName(ontologyIdentifier);
        // 校验对象属性是否存在
        var props = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier));
        if (CollectionUtils.isEmpty(props)) {
            log.warn("对象{}没有属性", ontologyIdentifier);
            return;
        }
        // 校验对象主键存在且属于主存储分组：主键的名称与类型由对象定义决定，这里不再约束列名
        var pk = props.stream().filter(v -> v.getIsPrimaryKey() != null && v.getIsPrimaryKey() == 1).findFirst();
        if (!pk.isPresent() || !StringUtils.equals(pk.get().getStorageGroup(), MAIN_STORAGE_GROUP)) {
            throw new BusinessException("对象" + ontologyIdentifier + "没有主键属性或主键不属于主存储分组");
        }
        String pkColumnName = pk.get().getApiName();
        // 检查属性数据源
        var alreadyBindProps = props.stream()
                .filter(p -> StringUtils.isNotEmpty(p.getDatasourceId()) && StringUtils.isNotEmpty(p.getDatasourceColumnName()))
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(alreadyBindProps)) {
            log.warn("对象{}所有属性都没有关联数据源", ontologyIdentifier);
            return;
        }
        // 处理已绑定数据源的属性
        var alreadyBindPropsMap = alreadyBindProps.stream().collect(Collectors.groupingBy(v -> v.getDatasourceId()));
        var pkDS = pk.get().getDatasourceId();
        if (StringUtils.isEmpty(pkDS)) {
            throw new BusinessException("对象" + ontologyIdentifier + "的主键属性" + pkColumnName + "未关联数据源，无法构建数据管道",
                    HttpStatus.BAD_REQUEST);
        }

        alreadyBindPropsMap.forEach((ds, list) -> {
            //主属性表
            if (ds.equals(pkDS)) {
                var columns = list.stream().map(p -> TableColumnDesc.builder()
                        .columnName(p.getDatasourceColumnName())
                        .type(OntologyDataTypeEnum.transfer2Pg(p.getPropertyType()))
                        .description(p.getDisplayName())
                        .isPrimaryKey(p.getApiName().equals(pkColumnName))
                        .build()).collect(Collectors.toList());
                //发送mq消息给数据组织层构建管道
                notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, pkDS, true, columns, null, null, DatasourceEventTypeEnum.CREATE_TABLE);
            }
            // 其他属性关联表
            else {
                var columns = list.stream().map(p -> TableColumnDesc.builder()
                        .columnName(p.getDatasourceColumnName())
                        .type(OntologyDataTypeEnum.transfer2Pg(p.getPropertyType()))
                        .description(p.getDisplayName())
                        .isPrimaryKey(p.getApiName().equals(pkColumnName))
                        .build()).collect(Collectors.toList());
                //增加和主属性关联列
                var mapping = tableFieldMappingMapper.selectBySourceAndTarget(schemaName, pkDS, ds);
                columns.add(TableColumnDesc.builder()
                        .columnName(mapping.getTargetColumnName())
                        .type(PrimaryKeyDdl.pgType(pk.get().getPropertyType()))
                        .isPrimaryKey(false)
                        .build());
                //发送mq消息给数据组织层构建管道
                notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, ds, false, columns, mapping.getSourceColumnName(), mapping.getTargetColumnName(), DatasourceEventTypeEnum.CREATE_TABLE);
            }
        });


    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void createCategory(PropertyCategoryCreateParam param) {
        var existCategory = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>().eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier()));
        var existCategoryMap = existCategory.stream().collect(Collectors.toMap(PropertyCategory::getId, v -> v));

        //校验parentId
        var parentId = param.getParentId();
        if (!((parentId.equals(0) && MapUtils.isEmpty(existCategoryMap))
                || (!parentId.equals(0) && existCategoryMap.containsKey(parentId)))) {
            throw new BusinessException("无效的parentId：" + parentId, HttpStatus.BAD_REQUEST);
        }

        var parentPath = parentId.equals(0) ? "" : existCategoryMap.get(parentId).getPath() + "/";

        var rootNode = CategoryNode.builder()
                .parentId(parentId)
                .children(param.getChildren())
                .name(param.getName())
                .path(parentPath + param.getName())
                .build();

        // 按层级 BFS，每层批量插入
        List<CategoryNode> currentLevel = Lists.newArrayList(rootNode);

        while (CollectionUtils.isNotEmpty(currentLevel)) {
            List<PropertyCategory> batchList = Lists.newArrayList();
            List<CategoryNode> nextLevel = Lists.newArrayList();
            for (var node : currentLevel) {
                var category = PropertyCategory.builder()
                        .ontologyUniqueIdentifier(param.getOntologyIdentifier())
                        .name(node.getName())
                        .parentId(node.getParentId())
                        .path(node.getPath())
                        .build();
                batchList.add(category);
            }
            // 当前层级批量插入
            propertyCategoryService.saveBatch(batchList);
            // 拿到自增 ID 后，构建下一层节点
            for (int i = 0; i < currentLevel.size(); i++) {
                var node = currentLevel.get(i);
                var generatedId = batchList.get(i).getId();
                if (CollectionUtils.isNotEmpty(node.getChildren())) {
                    for (var child : node.getChildren()) {
                        var childNode = CategoryNode.builder()
                                .parentId(generatedId)
                                .path(node.getPath() + "/" + child.getName())
                                .name(child.getName())
                                .children(child.getChildren())
                                .build();
                        nextLevel.add(childNode);
                    }
                }
            }
            currentLevel = nextLevel;
        }
    }

    @Override
    public PropertyCategoryVO getCategory(String ontologyUniqueIdentifier) {
        // 按 id 升序取出，分组后每层 children 即为 id 从小到大
        var categories = propertyCategoryService.list(
                new LambdaQueryWrapper<PropertyCategory>()
                        .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .orderByAsc(PropertyCategory::getId));
        if (CollectionUtils.isEmpty(categories)) {
            return null;
        }
        var categoryMap = categories.stream().collect(Collectors.groupingBy(
                PropertyCategory::getParentId, LinkedHashMap::new, Collectors.toList()));
        var roots = categoryMap.get(0);
        if (CollectionUtils.isEmpty(roots)) {
            return null;
        }
        Integer rootCategoryId = roots.get(0).getId();
        // query properties of this ontology, grouped by propertyCategoryId, so each category node carries its own properties
        var props = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));
        props.sort(propertyStorageOrder(OntologyProperty::getStorageGroup, OntologyProperty::getApiName));
        var propMap = props.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getPropertyCategoryId() != null ? p.getPropertyCategoryId() : rootCategoryId,
                        Collectors.mapping(DataConverter::convertToPropertyInfoVO, Collectors.toList())));
        // 属性上的 metadata 值只是键值，编辑器要用对象级 schema 树才知道能填哪些键、类型与候选值
        return buildCategoryVO(roots.get(0), categoryMap, propMap)
                .setMetadataSchema(getMetadataSchemaTree(ontologyUniqueIdentifier));
    }

    @Override
    public List<PropertyCategory> getPropertyCategoryList(String ontologyUniqueIdentifier) {
        return propertyCategoryService.list(
                new LambdaQueryWrapper<PropertyCategory>()
                        .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .orderByAsc(PropertyCategory::getId));
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void deleteCategory(PropertyCategoryDeleteParam param) {
        var parentCategory = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .eq(PropertyCategory::getId, param.getCategoryId()));
        PreconditionUtils.checkArgument(parentCategory != null, "分类节点" + param.getCategoryId() + "不存在", HttpStatus.BAD_REQUEST);

        // 查询所有关联节点（节点树）：精确匹配父节点自身，或以 "parentPath/" 为前缀的子孙节点
        var allCategories = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .and(w -> w.eq(PropertyCategory::getPath, parentCategory.getPath())
                        .or()
                        .likeRight(PropertyCategory::getPath, parentCategory.getPath() + "/")));
        if (CollectionUtils.isNotEmpty(allCategories)) {
            var categoryIds = allCategories.stream().map(PropertyCategory::getId).collect(Collectors.toList());
            var props = list(new LambdaQueryWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                    .in(OntologyProperty::getPropertyCategoryId, categoryIds));
            PreconditionUtils.checkArgument(CollectionUtils.isEmpty(props), "该分类节点下有关联的属性，不能删除", HttpStatus.FORBIDDEN);
            propertyCategoryService.removeByIds(categoryIds);
        }

    }

    /**
     * 修改节点名称、父节点
     *
     * @param param
     */
    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void updateCategory(PropertyCategoryUpdateParam param) {
        var category = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .eq(PropertyCategory::getId, param.getCategoryId()));
        PreconditionUtils.checkArgument(category != null, "分类节点" + param.getCategoryId() + "不存在", HttpStatus.BAD_REQUEST);

        var newParent = checkParentAndGet(param.getOntologyIdentifier(), category, param.getParentId());

        // 查询所有关联节点（节点树）：精确匹配父节点自身，或以 "parentPath/" 为前缀的子孙节点
        var allCategories = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .and(w -> w.eq(PropertyCategory::getPath, category.getPath())
                        .or()
                        .likeRight(PropertyCategory::getPath, category.getPath() + "/")));
        if (CollectionUtils.isNotEmpty(allCategories)) {
            var oldPath = category.getPath();
            var paths = oldPath.split("/");
            paths[paths.length - 1] = param.getName();
            // 移动到新父节点下时，路径前缀整体换成新父节点的路径
            var newPath = newParent == null ? String.join("/", paths) : newParent.getPath() + "/" + param.getName();
            allCategories.forEach(node -> {
                if (node.getId().equals(param.getCategoryId())) {
                    node.setName(param.getName());
                    node.setPath(newPath);
                    if (newParent != null) {
                        node.setParentId(newParent.getId());
                    }
                } else {
                    var updatedPath = newPath + node.getPath().substring(oldPath.length());
                    node.setPath(updatedPath);
                }
            });
            propertyCategoryService.updateBatchById(allCategories);
        }
    }

    /**
     * 校验新的 parentId 并返回对应的父节点；parentId 为空或与当前父节点相同时返回 null，表示本次不移动节点。
     * 属性分类树按对象 uniqueIdentifier 圈定作用域。
     */
    private PropertyCategory checkParentAndGet(String ontologyUniqueIdentifier, PropertyCategory category, Integer parentId) {

        if (parentId == null || parentId.equals(category.getParentId())) {
            return null;
        }
        PreconditionUtils.checkArgument(!parentId.equals(category.getId()), "parentId不能是自己", HttpStatus.BAD_REQUEST);
        // 属性分类树只有一个根节点（parentId=0），移动成第二个根节点会让子树在树查询里丢失
        PreconditionUtils.checkArgument(!parentId.equals(0), "parentId不能为0，属性分类树只支持一个根节点", HttpStatus.BAD_REQUEST);

        var existCategories = propertyCategoryService.list(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));
        var categoryMap = existCategories.stream().collect(Collectors.toMap(PropertyCategory::getId, v -> v));
        var newParent = categoryMap.get(parentId);
        PreconditionUtils.checkArgument(newParent != null, "无效的parentId：" + parentId, HttpStatus.BAD_REQUEST);

        // 沿新父节点的 parentId 父链上溯，命中自己即成环（visited 兼容已有的脏父链，保证循环能退出）
        var visited = new HashSet<Integer>();
        var currentId = newParent.getParentId();
        while (currentId != null && currentId != 0 && visited.add(currentId)) {
            PreconditionUtils.checkArgument(!currentId.equals(category.getId()), "parentId不能是自己的下级节点", HttpStatus.BAD_REQUEST);
            var ancestor = categoryMap.get(currentId);
            if (ancestor == null) {
                break;
            }
            currentId = ancestor.getParentId();
        }
        return newParent;
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void createMetadataSchema(PropertyMetadataSchemaCreateParam param) {
        var existMetadata = propertyMetadataSchemaService.list(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier()));
        var existMetadataMap = existMetadata.stream().collect(Collectors.toMap(PropertyMetadataSchema::getId, v -> v));
        //校验parentId
        var parentId = param.getParentId();
        if (!((parentId.equals(0) && MapUtils.isEmpty(existMetadataMap))
                || (!parentId.equals(0) && existMetadataMap.containsKey(parentId)))) {
            throw new BusinessException("无效的parentId：" + parentId, HttpStatus.BAD_REQUEST);
        }
        var parentPath = parentId.equals(0) ? "" : existMetadataMap.get(parentId).getPath() + "/";
        var rootNode = PropertyMetadataSchemaCreateParam.MetadataSchemaNode.builder()
                .parentId(parentId)
                .children(param.getChildren())
                .name(param.getName())
                .path(parentPath + param.getName())
                .valueType(param.getValueType())
                .value(param.getValue())
                .enumValues(param.getEnumValues())
                .build();

        // 按层级 BFS，每层批量插入
        List<PropertyMetadataSchemaCreateParam.MetadataSchemaNode> currentLevel = Lists.newArrayList(rootNode);

        while (CollectionUtils.isNotEmpty(currentLevel)) {
            List<PropertyMetadataSchema> batchList = Lists.newArrayList();
            List<PropertyMetadataSchemaCreateParam.MetadataSchemaNode> nextLevel = Lists.newArrayList();
            for (var node : currentLevel) {
                var resolvedType = resolveValueType(node.getValueType(), node.getEnumValues());
                var resolvedValue = resolveValue(node.getValue(), node.getEnumValues());
                PreconditionUtils.checkArgument(resolvedType != MetadataValueTypeEnum.ENUM || StringUtils.isNotBlank(resolvedValue),
                        "枚举类型必须填写枚举值，节点：" + node.getPath(), HttpStatus.BAD_REQUEST);
                var schema = PropertyMetadataSchema.builder()
                        .ontologyUniqueIdentifier(param.getOntologyIdentifier())
                        .name(node.getName())
                        .parentId(node.getParentId())
                        .path(node.getPath())
                        .valueType(resolvedType)
                        .value(resolvedValue)
                        .build();
                batchList.add(schema);
            }
            // 当前层级批量插入
            propertyMetadataSchemaService.saveBatch(batchList);
            // 拿到自增 ID 后，构建下一层节点
            for (int i = 0; i < currentLevel.size(); i++) {
                var node = currentLevel.get(i);
                var generatedId = batchList.get(i).getId();
                if (CollectionUtils.isNotEmpty(node.getChildren())) {
                    for (var child : node.getChildren()) {
                        var childNode = PropertyMetadataSchemaCreateParam.MetadataSchemaNode.builder()
                                .parentId(generatedId)
                                .path(node.getPath() + "/" + child.getName())
                                .name(child.getName())
                                .children(child.getChildren())
                                .valueType(child.getValueType())
                                .value(child.getValue())
                                .enumValues(child.getEnumValues())
                                .build();
                        nextLevel.add(childNode);
                    }
                }
            }
            currentLevel = nextLevel;
        }
    }

    /**
     * 只修改名称和枚举值列表
     *
     * @param param
     */
    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void updateMetadataSchema(PropertyMetadataSchemaUpdateParam param) {
        //校验是否存在已赋值的属性
        var props = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .isNotNull(OntologyProperty::getMetadata));
        PreconditionUtils.checkArgument(CollectionUtils.isEmpty(props), "元数据schema下有已赋值的属性，不能修改", HttpStatus.FORBIDDEN);

        var parentSchema = propertyMetadataSchemaService.getOne(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .eq(PropertyMetadataSchema::getId, param.getMetadataSchemaId()));
        PreconditionUtils.checkArgument(parentSchema != null, "元数据节点" + param.getMetadataSchemaId() + "不存在", HttpStatus.BAD_REQUEST);
        // 查询所有关联元数据：精确匹配父节点自身，或以 "parentPath/" 为前缀的子孙节点
        var allSchemas = propertyMetadataSchemaService.list(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .and(w -> w.eq(PropertyMetadataSchema::getPath, parentSchema.getPath())
                        .or()
                        .likeRight(PropertyMetadataSchema::getPath, parentSchema.getPath() + "/")));
        if (CollectionUtils.isNotEmpty(allSchemas)) {
            var oldPath = parentSchema.getPath();
            final String newPath;
            final Integer newParentId;
            if (param.getParentId() != null && !param.getParentId().equals(parentSchema.getParentId())) {
                var targetParentId = param.getParentId();
                String parentPath;
                if (targetParentId.equals(0)) {
                    PreconditionUtils.checkArgument(Integer.valueOf(0).equals(parentSchema.getParentId()),
                            "对象仅允许一个根节点，不能将其他节点移动为根", HttpStatus.BAD_REQUEST);
                    parentPath = "";
                } else {
                    var targetParent = propertyMetadataSchemaService.getOne(new LambdaQueryWrapper<PropertyMetadataSchema>()
                            .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                            .eq(PropertyMetadataSchema::getId, targetParentId));
                    PreconditionUtils.checkArgument(targetParent != null, "父节点" + targetParentId + "不存在", HttpStatus.BAD_REQUEST);
                    PreconditionUtils.checkArgument(!targetParent.getPath().equals(oldPath)
                                    && !targetParent.getPath().startsWith(oldPath + "/"),
                            "不能将节点移动到自身或其子孙节点下", HttpStatus.BAD_REQUEST);
                    parentPath = targetParent.getPath() + "/";
                }
                newPath = parentPath + param.getName();
                newParentId = targetParentId;
            } else {
                var paths = oldPath.split("/");
                paths[paths.length - 1] = param.getName();
                newPath = String.join("/", paths);
                newParentId = parentSchema.getParentId();
            }
            var collision = propertyMetadataSchemaService.getOne(new LambdaQueryWrapper<PropertyMetadataSchema>()
                    .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                    .eq(PropertyMetadataSchema::getPath, newPath)
                    .ne(PropertyMetadataSchema::getId, param.getMetadataSchemaId()));
            PreconditionUtils.checkArgument(collision == null, "目标父节点下已存在同名节点：" + param.getName(), HttpStatus.BAD_REQUEST);
            var newType = param.getValueType();
            var newValue = param.getValue();
            if (newType == null && CollectionUtils.isNotEmpty(param.getEnumValues())) {
                newType = MetadataValueTypeEnum.ENUM;
                if (newValue == null) {
                    newValue = String.join(",", param.getEnumValues());
                }
            }
            var finalType = newType;
            var finalValue = newValue;
            allSchemas.forEach(schema -> {
                if (schema.getId().equals(param.getMetadataSchemaId())) {
                    schema.setName(param.getName());
                    if (finalType != null) {
                        schema.setValueType(finalType).setValue(finalValue);
                    } else if (finalValue != null) {
                        schema.setValue(finalValue);
                    }
                    schema.setPath(newPath);
                    schema.setParentId(newParentId);
                } else {
                    var updatedPath = newPath + schema.getPath().substring(oldPath.length());
                    schema.setPath(updatedPath);
                }
            });
            propertyMetadataSchemaService.updateBatchById(allSchemas);
            // updateBatchById 忽略 null 字段：显式传了类型但值为 null 时需清空 value（如 RANGE→INPUT）
            if (finalType != null && finalValue == null) {
                propertyMetadataSchemaService.update(new LambdaUpdateWrapper<PropertyMetadataSchema>()
                        .eq(PropertyMetadataSchema::getId, param.getMetadataSchemaId())
                        .set(PropertyMetadataSchema::getValue, null));
            }
        }
    }


    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void deleteMetadataSchema(PropertyMetadataSchemaDeleteParam param) {

        var parentMetadata = propertyMetadataSchemaService.getOne(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .eq(PropertyMetadataSchema::getId, param.getMetadataSchemaId()));
        PreconditionUtils.checkArgument(parentMetadata != null, "无效的metadata schema节点" + param.getMetadataSchemaId() + "不存在", HttpStatus.BAD_REQUEST);

        // 查询所有关联节点（节点树）：精确匹配父节点自身，或以 "parentPath/" 为前缀的子孙节点
        var allMetadata = propertyMetadataSchemaService.list(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                .and(w -> w.eq(PropertyMetadataSchema::getPath, parentMetadata.getPath())
                        .or()
                        .likeRight(PropertyMetadataSchema::getPath, parentMetadata.getPath() + "/")));
        if (CollectionUtils.isNotEmpty(allMetadata)) {
            var ids = allMetadata.stream().map(PropertyMetadataSchema::getId).collect(Collectors.toList());
            var props = list(new LambdaQueryWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getOntologyUniqueIdentifier, param.getOntologyIdentifier())
                    .isNotNull(OntologyProperty::getMetadata));
            PreconditionUtils.checkArgument(CollectionUtils.isEmpty(props), "元数据schema下有已赋值的属性，不能删除", HttpStatus.FORBIDDEN);
            propertyMetadataSchemaService.removeByIds(ids);
        }
    }

    @Override
    public JsonNode getMetadataSchema(String ontologyUniqueIdentifier) {
        var schemas = propertyMetadataSchemaService.list(new LambdaQueryWrapper<PropertyMetadataSchema>()
                .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));

        if (CollectionUtils.isEmpty(schemas)) {
            return null;
        }

        Set<String> allPaths = schemas.stream()
                .map(PropertyMetadataSchema::getPath)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.toSet());

        ObjectNode root = jsonMapper.createObjectNode();

        for (var schema : schemas) {
            String path = schema.getPath();
            if (StringUtils.isEmpty(path)) {
                continue;
            }
            String[] parts = path.split("/");
            ObjectNode current = root;
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                boolean isLast = (i == parts.length - 1);
                boolean isLeaf = isLast && allPaths.stream().noneMatch(p -> p.startsWith(path + "/"));

                if (isLeaf) {
                    String value = schema.getValue();
                    current.put(part, StringUtils.isEmpty(value) ? "" : value);
                } else {
                    if (!current.has(part)) {
                        current.set(part, jsonMapper.createObjectNode());
                    }
                    current = (ObjectNode) current.get(part);
                }
            }
        }

        return root;
    }

    @Override
    public PropertyMetadataSchemaVO getMetadataSchemaTree(String ontologyUniqueIdentifier) {
        var schemas = propertyMetadataSchemaService.list(
                new LambdaQueryWrapper<PropertyMetadataSchema>()
                        .eq(PropertyMetadataSchema::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));
        if (CollectionUtils.isEmpty(schemas)) {
            return null;
        }
        var schemaMap = schemas.stream().collect(Collectors.groupingBy(PropertyMetadataSchema::getParentId));
        var roots = schemaMap.get(0);
        if (CollectionUtils.isEmpty(roots)) {
            return null;
        }
        return buildSchemaVO(roots.get(0), schemaMap);
    }


    /**
     * 1 属性自动关联数据源
     * 2 发送mq消息给数据层构建数据管道
     * <p>
     * 说明：1 只针对未关联数据源的属性
     * 2 实体表列的数据只做增量更新，删除属性不会同步删除实体表的列，需要人工确认后通过后门接口删除
     * 3 修改属性数据类型：先解绑属性已有数据源，再修改属性类型，最后重新绑定数据源
     * 4 重新绑定时若目标列已存在且列类型与属性映射类型冲突：实体表无数据则直接修改列类型后绑定；
     * 实体表已有实例数据则该属性不绑定、不改动该列，明细在返回结果的blockedItems中给出；主键id冲突时整单失败
     *
     * @param ontologyIdentifier
     */
    @Transactional(transactionManager = "datalakeTransactionManager")
    @Override
    public AutoBindDatasourceResultVO autoBindDatasource(String ontologyIdentifier) {
        var ontology = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getUniqueIdentifier, ontologyIdentifier));
        // 获取schemaName
        var schemaName = resolveSchemaName(ontologyIdentifier);
        // 校验对象属性是否存在
        var props = list(new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier));
        if (CollectionUtils.isEmpty(props)) {
            log.warn("对象{}没有属性", ontologyIdentifier);
            return autoBindResult(0, 0, Lists.newArrayList(), "对象" + ontologyIdentifier + "没有属性，无需关联数据源");
        }
        String mainStorageGroup = "main";
        // 校验对象主键存在且属于主存储分组：主键的名称由对象定义决定，这里不再约束必须叫 id
        var pk = props.stream().filter(v -> v.getIsPrimaryKey() != null && v.getIsPrimaryKey() == 1).findFirst();
        if (!pk.isPresent() || !StringUtils.equals(pk.get().getStorageGroup(), MAIN_STORAGE_GROUP)) {
            throw new BusinessException("对象" + ontologyIdentifier + "没有主键属性或主键不属于主存储分组");
        }
        String pkColumnName = pk.get().getApiName();
        ensureTitleKey(ontologyIdentifier, props, pk.get());
        // 检查属性数据源
        var notBindProps = props.stream()
                .filter(p -> StringUtils.isEmpty(p.getDatasourceId()) && StringUtils.isEmpty(p.getDatasourceColumnName()))
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(notBindProps)) {
            var totalBoundCount = autoBindBoundTotal(props);
            log.warn("对象{}所有属性已关联数据源", ontologyIdentifier);
            return autoBindResult(0, totalBoundCount, Lists.newArrayList(), autoBindMessage(0, totalBoundCount, Lists.newArrayList()));
        }
        // 处理未绑定数据源的属性
        var notBindPropsMap = notBindProps.stream().collect(Collectors.groupingBy(v -> v.getStorageGroup()));
        var pkDS = pk.get().getDatasourceId();
        var mainDS = StringUtils.isEmpty(pkDS) ? ontology.getApiName() : pkDS;
        // 主键类型要能落 DDL：整型自增、字符串走默认值，其余类型建出来的表既补不出主键值也撑不住身份语义
        var pkType = pk.get().getPropertyType();
        if (!PrimaryKeyDdl.isSupportedType(pkType)) {
            throw new BusinessException("对象" + ontologyIdentifier + "主键属性" + pkColumnName + "的数据类型仅支持Int、Long、String，当前为"
                    + (pkType == null ? "空" : pkType.getValue()) + "，请先调整主键属性类型", HttpStatus.BAD_REQUEST);
        }
        PrimaryKeyDdl.checkIdentifierLength(pkColumnName, "主键列名");
        PrimaryKeyDdl.checkIdentifierLength(mainDS + "_" + pkColumnName, "主子表关联列名");
        // 主表已在湖上存在时平台不会替它改主键定义，因此要求它声明的主键就是对象主键对应的那一列
        if (Boolean.TRUE.equals(tableMetadataMapper.isTableExist(schemaName, mainDS))) {
            checkPrimaryKeyDatasourceColumn(schemaName, pkType, PropertyDatasourceParam.builder()
                    .datasourceId(mainDS)
                    .datasourceColumnName(pkColumnName)
                    .build());
        }

        // 先判定再执行DDL：实体表已有实例数据时，类型冲突的列不绑定也不改动；空表则交由addColumns改列类型
        Map<String, List<OntologyProperty>> bindablePropsMap = Maps.newLinkedHashMap();
        Map<String, Boolean> tableExistMap = Maps.newHashMap();
        List<AutoBindDatasourceResultVO.BlockedItem> blockedItems = Lists.newArrayList();
        for (var entry : notBindPropsMap.entrySet()) {
            var storageGroup = entry.getKey();
            var tableName = groupTableName(mainDS, storageGroup);
            tableExistMap.computeIfAbsent(tableName, name -> Boolean.TRUE.equals(tableMetadataMapper.isTableExist(schemaName, name)));
            Map<String, String> columnTypes = Maps.newHashMap();
            tableMetadataMapper.queryColumnMetadata(schemaName, tableName)
                    .forEach(column -> columnTypes.put(column.getColumnName(), StringUtils.defaultString(column.getType())));
            List<OntologyProperty> bindableProps = Lists.newArrayList();
            Boolean tableHasData = null;
            for (var prop : entry.getValue()) {
                var propertyType = prop.getPropertyType();
                var expectedType = OntologyDataTypeEnum.transfer2Pg(propertyType);
                if (StringUtils.isEmpty(expectedType)) {
                    blockedItems.add(autoBindBlockedItem(prop, storageGroup, tableName, null, null,
                            "属性类型【" + (propertyType == null ? "空" : propertyType.getValue()) + "】暂不支持映射数据源列类型"));
                    continue;
                }
                var actualType = columnTypes.get(prop.getApiName());
                if (actualType == null || isColumnTypeEquivalent(actualType, expectedType)) {
                    bindableProps.add(prop);
                    continue;
                }
                if (tableHasData == null) {
                    tableHasData = Boolean.TRUE.equals(tableMetadataMapper.hasAnyRow(schemaName, tableName));
                }
                if (tableHasData) {
                    blockedItems.add(autoBindBlockedItem(prop, storageGroup, tableName, actualType, expectedType,
                            "实体表【" + tableName + "】已有实例数据，列【" + prop.getApiName() + "】当前类型【" + actualType
                                    + "】与属性映射类型【" + expectedType + "】冲突，跳过绑定以保留已有数据"));
                } else {
                    bindableProps.add(prop);
                }
            }
            if (CollectionUtils.isNotEmpty(bindableProps)) {
                bindablePropsMap.put(storageGroup, bindableProps);
            }
        }
        // 主键绑不上时实体节点同步与数据管道都无法建立，不做部分绑定
        var blockedPk = blockedItems.stream()
                .filter(v -> mainStorageGroup.equals(v.getStorageGroup()) && pkColumnName.equals(v.getPropertyApiName()))
                .findFirst();
        if (blockedPk.isPresent()) {
            throw new BusinessException("对象" + ontologyIdentifier + "主键属性" + pkColumnName + "无法关联数据源："
                    + blockedPk.get().getReason(), HttpStatus.BAD_REQUEST);
        }
        if (bindablePropsMap.isEmpty()) {
            var totalBoundCount = autoBindBoundTotal(props);
            var blockedMessage = autoBindMessage(0, totalBoundCount, blockedItems);
            log.warn("对象{}属性自动关联数据源未绑定任何属性：{}", ontologyIdentifier, blockedMessage);
            return autoBindResult(0, totalBoundCount, blockedItems, blockedMessage);
        }

        bindablePropsMap.forEach((storageGroup, list) -> {
            //主属性表
            if (storageGroup.equals(mainStorageGroup)) {
                //检查表名是否存在：不存在创建新表，存在添加列
                var exist = Boolean.TRUE.equals(tableExistMap.get(mainDS));
                var columns = list.stream().map(p -> {
                    var column = TableColumnDesc.builder()
                            .columnName(p.getApiName())
                            .type(OntologyDataTypeEnum.transfer2Pg(p.getPropertyType()))
                            .description(p.getDisplayName())
                            .isPrimaryKey(p.getApiName().equals(pkColumnName))
                            .build();
                    if (Boolean.TRUE.equals(column.getIsPrimaryKey())) {
                        PrimaryKeyDdl.fillPrimaryKeyColumn(column, p.getPropertyType());
                    }
                    return column;
                }).collect(Collectors.toList());
                if (!exist) {
                    // 主键属性这次不在待绑定清单里时（已回填过列名），建表仍要带上它，否则会建出一张没有主键的表
                    if (columns.stream().noneMatch(v -> Boolean.TRUE.equals(v.getIsPrimaryKey()))) {
                        var pkColumn = TableColumnDesc.builder()
                                .columnName(pkColumnName)
                                .description(StringUtils.defaultIfEmpty(pk.get().getDisplayName(), "主键"))
                                .isPrimaryKey(true)
                                .build();
                        PrimaryKeyDdl.fillPrimaryKeyColumn(pkColumn, pkType);
                        columns.add(0, pkColumn);
                    }
                    //创建新表
                    var table = TableDesc.builder()
                            .description(ontology.getDisplayName())
                            .tableName(mainDS)
                            .hasPrimaryKey(true)
                            .build();
                    tableMetadataMapper.createTable(schemaName, table, columns);
                    //发送mq消息给数据组织层构建管道
                    notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, mainDS, true, columns, null, null, DatasourceEventTypeEnum.CREATE_TABLE);
                } else {
                    //创建列
                    tableMetadataMapper.addColumns(schemaName, mainDS, columns);
                    //发送mq消息给数据组织层构建管道
                    notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, mainDS, true, columns, null, null, DatasourceEventTypeEnum.ADD_COLUMN);
                }
                //更新数据源属性
                list.forEach(p -> p.setDatasourceId(mainDS).setDatasourceColumnName(p.getApiName()).setDatasourceSchema(schemaName));
            }
            // 其他属性关联表
            else {
                var tableName = groupTableName(mainDS, storageGroup);
                //检查表名是否存在：不存在创建新表，存在添加列
                var exist = Boolean.TRUE.equals(tableExistMap.get(tableName));
                var columns = list.stream().map(p -> TableColumnDesc.builder()
                        .columnName(p.getApiName())
                        .type(OntologyDataTypeEnum.transfer2Pg(p.getPropertyType()))
                        .description(p.getDisplayName())
                        // 子表在湖上的主键永远是建表自带的 id，与对象主键无关
                        .isPrimaryKey(false)
                        .build()).collect(Collectors.toList());
                //增加和主属性关联列
                var relatedColumn = mainDS + "_" + pkColumnName;
                if (!exist) {
                    columns.add(TableColumnDesc.builder()
                            .columnName(relatedColumn)
                            .type(PrimaryKeyDdl.pgType(pkType))
                            .description(ontology.getDisplayName() + "主键")
                            .isPrimaryKey(false)
                            .build());
                    //创建新表
                    var table = TableDesc.builder()
                            .description(ontology.getDisplayName() + "_" + storageGroup)
                            .tableName(tableName)
                            .build();
                    tableMetadataMapper.createTable(schemaName, table, columns);
                    //创建关联舰的索引
                    var indexName = PrimaryKeyDdl.shortenIdentifier(tableName + "_" + relatedColumn + "_idx");
                    tableMetadataMapper.createIndex(schemaName, table.getTableName(), relatedColumn, indexName);
                    //插入属性表关联关系
                    tableFieldMappingMapper.insertMapping(schemaName, TableFieldMapping.builder()
                            .sourceTableName(mainDS)
                            .sourceColumnName(pkColumnName)
                            .targetTableName(tableName)
                            .targetColumnName(relatedColumn)
                            .build());
                    //发送mq消息给数据组织层构建管道
                    notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, tableName, false, columns, pkColumnName, relatedColumn, DatasourceEventTypeEnum.CREATE_TABLE);
                } else {
                    //创建列
                    tableMetadataMapper.addColumns(schemaName, tableName, columns);
                    // 检查并添加缺失的关联列
                    var columnTypes = Maps.<String, String>newHashMap();
                    tableMetadataMapper.queryColumnMetadata(schemaName, tableName)
                            .forEach(column -> columnTypes.put(column.getColumnName(), StringUtils.defaultString(column.getType())));
                    if (!columnTypes.containsKey(relatedColumn)) {
                        tableMetadataMapper.addColumns(schemaName, tableName, Lists.newArrayList(TableColumnDesc.builder()
                                .columnName(relatedColumn)
                                .type(PrimaryKeyDdl.pgType(pkType))
                                .description(ontology.getDisplayName() + "主键")
                                .isPrimaryKey(false)
                                .build()));
                        var indexName = PrimaryKeyDdl.shortenIdentifier(tableName + "_" + relatedColumn + "_idx");
                        tableMetadataMapper.createIndex(schemaName, tableName, relatedColumn, indexName);
                        log.info("对象{}关联表{}已存在但关联列{}缺失，已补充创建", ontologyIdentifier, tableName, relatedColumn);
                    }
                    //发送mq消息给数据组织层构建管道
                    notifyEntityTableSchemaChange(ontologyIdentifier, schemaName, tableName, false, columns, pkColumnName, relatedColumn, DatasourceEventTypeEnum.ADD_COLUMN);
                    // 表已存在时，检查并创建缺失的映射关系
                    var existMapping = tableFieldMappingMapper.selectBySourceAndTarget(schemaName, mainDS, tableName);
                    if (existMapping == null) {
                        tableFieldMappingMapper.insertMapping(schemaName, TableFieldMapping.builder()
                                .sourceTableName(mainDS)
                                .sourceColumnName(pkColumnName)
                                .targetTableName(tableName)
                                .targetColumnName(relatedColumn)
                                .build());
                        log.info("对象{}关联表{}已存在但映射缺失，已补充创建映射", ontologyIdentifier, tableName);
                    }
                }
                //更新数据源属性
                list.forEach(p -> p.setDatasourceId(tableName).setDatasourceColumnName(p.getApiName()).setDatasourceSchema(schemaName));
            }
        });
        //批量更新对象属性数据源
        var bindDsProps = bindablePropsMap.values().stream().flatMap(List::stream).collect(Collectors.toList());
        updateBatchById(bindDsProps);
        // props与bindDsProps是同一批对象实例，DDL阶段已就地回填datasource字段，可直接统计累计已绑定数
        var totalBoundCount = autoBindBoundTotal(props);
        var message = autoBindMessage(bindDsProps.size(), totalBoundCount, blockedItems);
        if (CollectionUtils.isNotEmpty(blockedItems)) {
            log.warn("对象{}属性自动关联数据源部分跳过：{}", ontologyIdentifier, message);
            blockedItems.forEach(item -> log.warn("被阻止的属性: {} (存储分组={}, 原因={})", 
                    item.getPropertyApiName(), item.getStorageGroup(), item.getReason()));
        }
        return autoBindResult(bindDsProps.size(), totalBoundCount, blockedItems, message);
    }

    /** 未显式指定名称键时，让主键同时承担实例展示名称。 */
    void ensureTitleKey(String ontologyIdentifier, List<OntologyProperty> props, OntologyProperty primaryProperty) {
        var hasTitleKey = props.stream().anyMatch(p -> p.getIsTitleKey() != null && p.getIsTitleKey() == 1);
        if (hasTitleKey) {
            return;
        }
        primaryProperty.setIsTitleKey(1);
        if (!updateById(primaryProperty)) {
            throw new BusinessException("对象" + ontologyIdentifier + "自动将主键" + primaryProperty.getApiName()
                    + "设为名称键失败", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        log.info("对象{}未指定名称键，已自动将主键属性{}设为名称键", ontologyIdentifier, primaryProperty.getApiName());
    }


    @Override
    public List<String> getStorageGroup(String ontologyUniqueIdentifier) {
        var props = list(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier));

        var groups = props.stream()
                .map(OntologyProperty::getStorageGroup)
                .collect(Collectors.toSet());

        var main = "main";
        List<String> result = Lists.newArrayList(main);
        groups.stream()
                .filter(group -> !main.equals(group))
                .sorted()
                .forEach(result::add);
        return result;
    }

    private PropertyMetadataSchemaVO buildSchemaVO(PropertyMetadataSchema schema, Map<Integer, List<PropertyMetadataSchema>> schemaMap) {
        var vo = new PropertyMetadataSchemaVO()
                .setValueType(schema.getValueType())
                .setValue(schema.getValue())
                .setSchemaId(schema.getId())
                .setParentId(schema.getParentId())
                .setName(schema.getName());
        var children = schemaMap.get(schema.getId());
        if (CollectionUtils.isNotEmpty(children)) {
            vo.setChildren(children.stream()
                    .map(child -> buildSchemaVO(child, schemaMap))
                    .collect(Collectors.toList()));
        }
        return vo;
    }

    /** valueType 未传时：旧 enumValues 非空视为 ENUM（兼容旧导出文件/旧前端），否则默认 INPUT */
    private MetadataValueTypeEnum resolveValueType(MetadataValueTypeEnum valueType, List<String> enumValues) {
        if (valueType != null) {
            return valueType;
        }
        return CollectionUtils.isNotEmpty(enumValues) ? MetadataValueTypeEnum.ENUM : MetadataValueTypeEnum.INPUT;
    }

    private String resolveValue(String value, List<String> enumValues) {
        if (value != null) {
            return value;
        }
        return CollectionUtils.isNotEmpty(enumValues) ? String.join(",", enumValues) : null;
    }

    private PropertyCategoryVO buildCategoryVO(PropertyCategory category,
                                               Map<Integer, List<PropertyCategory>> categoryMap,
                                               Map<Integer, List<OntologyPropertyInfoVO>> propMap) {
        var vo = new PropertyCategoryVO()
                .setCategoryId(category.getId())
                .setName(category.getName());
        var propInfos = propMap.get(category.getId());
        if (CollectionUtils.isNotEmpty(propInfos)) {
            vo.setPropertyInfos(propInfos);
        }
        var children = categoryMap.get(category.getId());
        if (CollectionUtils.isNotEmpty(children)) {
            vo.setChildren(children.stream()
                    .map(child -> buildCategoryVO(child, categoryMap, propMap))
                    .collect(Collectors.toList()));
        }
        return vo;
    }

    /** 属性列表统一排序口径：main 分组最先、其它分组按名称升序，组内 id 属性最前、其余按 apiName 升序（均大小写不敏感）。 */
    private static <T> Comparator<T> propertyStorageOrder(Function<T, String> storageGroup, Function<T, String> apiName) {
        return Comparator
                .comparingInt((T v) -> MAIN_STORAGE_GROUP.equals(defaultStorageGroup(storageGroup.apply(v))) ? 0 : 1)
                .thenComparing(v -> defaultStorageGroup(storageGroup.apply(v)), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(v -> "id".equalsIgnoreCase(apiName.apply(v)) ? 0 : 1)
                .thenComparing(apiName, String.CASE_INSENSITIVE_ORDER);
    }

    /** 存储分组为空视为主分组。 */
    private static String defaultStorageGroup(String storageGroup) {
        return StringUtils.defaultIfBlank(storageGroup, MAIN_STORAGE_GROUP);
    }


    /**
     * 先只考虑这两种case
     * CREATE_TABLE(1, "创建实体属性表（主表或关联表）"),
     * ADD_COLUMN(2, "添加实体表属性"),
     *
     * @param tableName
     * @param columns
     * @param eventType
     */
    @SneakyThrows
    private void notifyEntityTableSchemaChange(String ontologyUniqueIdentifier,
                                               String schemaName,
                                               String tableName,
                                               Boolean isMainTable,
                                               List<TableColumnDesc> columns,
                                               String associatedColumnName,
                                               String associateKeyColumnName,
                                               DatasourceEventTypeEnum eventType) {

        var columnDTOList = columns.stream().map(v -> EntityDatasourceColumnDTO.builder()
                        .isPrimaryKey(v.getIsPrimaryKey())
                        .description(v.getDescription())
                        .columnName(v.getColumnName())
                        .datasourceColumnType(v.getType())
                        .isAssociateKey(StringUtils.equals(v.getColumnName(), associateKeyColumnName))
                        .associateColumnName(StringUtils.equals(v.getColumnName(), associateKeyColumnName) ? associatedColumnName : null)
                        .build())
                .collect(Collectors.toList());

        // 未声明主键的建表语句（各子表分组）会给这张表自带 id SERIAL PRIMARY KEY，消息里同步补上这一列；
        // 主存储分组这次一定带着对象主键列，不会走到这里
        if (DatasourceEventTypeEnum.CREATE_TABLE.equals(eventType)
                && columnDTOList.stream().noneMatch(v -> Boolean.TRUE.equals(v.getIsPrimaryKey()))) {
            columnDTOList.add(EntityDatasourceColumnDTO.builder()
                    .isAssociateKey(false)
                    .isPrimaryKey(true)
                    .description("主键")
                    .columnName("id")
                    .datasourceColumnType("int4")
                    .build());
        }

        var datasourceDTO = EntityDatasourceDTO.builder()
                .tableName("entity_datasource." + schemaName + "." + tableName)
                .isMainDatasource(isMainTable)
                .columns(columnDTOList)
                .build();

        var changeEventDTO = EntityDatasourceSchemaChangeEventDTO.builder()
                .ontologyUniqueIdentifier(ontologyUniqueIdentifier)
                .type(eventType)
                .datasource(Lists.newArrayList(datasourceDTO))
                .build();

        producer.sendMessage(routingKey, jsonMapper.writeValueAsString(changeEventDTO));
    }


    /**
     * 主键校验：全对象唯一 + 类型可落湖；手动关联时还必须是数据湖表声明的那一列且类型同族。
     * 主键列名本身不再约束（历史上写死必须叫 id）。
     */
    private void checkPrimaryKey(String ontologyId, List<OntologyProperty> properties, OntologyDataTypeEnum dataType,
                                PropertyDatasourceParam datasource) {
        var existPrimaryKey = properties.stream()
                .filter(v -> v.getIsPrimaryKey() != null && v.getIsPrimaryKey() == 1)
                .findFirst();
        PreconditionUtils.checkArgument(!existPrimaryKey.isPresent(), "属性主键已存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(PrimaryKeyDdl.isSupportedType(dataType),
                "主键属性的数据类型仅支持Int、Long、String，当前为" + dataType, HttpStatus.BAD_REQUEST);
        if (datasource == null || StringUtils.isEmpty(datasource.getDatasourceId())) {
            // 只定义对象、还没关联数据源，湖表侧的校验留到关联时做
            return;
        }
        // schema 优先取请求里显式带的那个，为空再按对象所在空间推导：datasource_schema 历史上有空串，只认它会误判成表不存在
        var schemaName = StringUtils.defaultIfEmpty(datasource.getSchemaName(), resolveSchemaName(ontologyId));
        checkPrimaryKeyDatasourceColumn(schemaName, dataType, datasource);
    }

    /**
     * 手动关联时校验选中的列就是数据湖表声明的主键列，且类型与对象主键同族。
     * <p>这里用 {@code queryColumnMetadata} 而不是 {@code queryPrimaryKeyColumnName}：后者对不存在的表会因
     * {@code ::regclass} 直接抛数据库错误，复合主键又会返回多行撞 MyBatis 的单值返回。一次列查询能同时拿到
     * "表在不在 / 有没有主键 / 是不是复合 / 列类型"，四种情况文案分开，用户能直接看出改哪里。
     */
    private void checkPrimaryKeyDatasourceColumn(String schemaName, OntologyDataTypeEnum dataType, PropertyDatasourceParam datasource) {
        var ds = datasource.getDatasourceId();
        var pk = datasource.getDatasourceColumnName();
        PreconditionUtils.checkArgument(StringUtils.isNotEmpty(pk), "主键属性必须指定对应的数据源列名", HttpStatus.BAD_REQUEST);
        var lakeColumns = tableMetadataMapper.queryColumnMetadata(schemaName, ds);
        PreconditionUtils.checkArgument(CollectionUtils.isNotEmpty(lakeColumns),
                "数据源表不存在或没有列：" + schemaName + "." + ds, HttpStatus.BAD_REQUEST);
        var lakePrimaryKeys = lakeColumns.stream()
                .filter(v -> Boolean.TRUE.equals(v.getIsPrimaryKey()))
                .map(TableColumnDesc::getColumnName)
                .collect(Collectors.toList());
        PreconditionUtils.checkArgument(!lakePrimaryKeys.isEmpty(),
                "数据源表" + ds + "没有主键，无法作为对象的主存储分组", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(lakePrimaryKeys.size() == 1,
                "数据源表" + ds + "的主键是复合主键（" + String.join("、", lakePrimaryKeys)
                        + "），平台只支持单列主键", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(StringUtils.equals(lakePrimaryKeys.get(0), pk),
                "属性主键不是数据源表的主键：表" + ds + "的主键列是" + lakePrimaryKeys.get(0), HttpStatus.BAD_REQUEST);
        var lakeColumn = lakeColumns.stream()
                .filter(v -> StringUtils.equals(v.getColumnName(), pk))
                .findFirst();
        PreconditionUtils.checkArgument(lakeColumn.isPresent(), "数据源列不存在：" + ds + "." + pk, HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(PrimaryKeyDdl.isTypeMatched(dataType, lakeColumn.get().getType()),
                "对象主键类型为" + dataType + "，与数据源列" + ds + "." + pk + "的类型" + lakeColumn.get().getType()
                        + "不一致，无法作为主键", HttpStatus.BAD_REQUEST);
    }

    private void checkTitleKey(List<OntologyProperty> properties) {
        var existTitleKey = properties.stream().filter(v -> v.getIsTitleKey() == 1).findFirst();
        PreconditionUtils.checkArgument(!existTitleKey.isPresent(), "属性标题键已存在", HttpStatus.BAD_REQUEST);
    }

    private void checkDatasourceColumnName(List<OntologyProperty> properties, PropertyDatasourceParam datasource) {
        if (datasource != null) {
            var sameDsProp = properties.stream().filter(v -> StringUtils.equals(v.getDatasourceId(), datasource.getDatasourceId())
                    && StringUtils.equals(v.getDatasourceColumnName(), datasource.getDatasourceColumnName())).findFirst();
            PreconditionUtils.checkArgument(!sameDsProp.isPresent(), "数据源和列已关联到已有属性上", HttpStatus.BAD_REQUEST);
        }
    }

    private void checkApiName(List<OntologyProperty> properties, String apiName) {
        // 不区分大小写：name 与 NAME 在 CDC 侧会被当成同一列，必须拦住
        var apiNameProp = properties.stream().filter(v -> StringUtils.equalsIgnoreCase(v.getApiName(), apiName)).findFirst();
        PreconditionUtils.checkArgument(!apiNameProp.isPresent(), "属性apiName已存在:" + apiName, HttpStatus.BAD_REQUEST);
    }


    private boolean isTitleKeyChanged(OntologyProperty original, OntologyPropertyUpdateParam param) {
        boolean wasTitleKey = original.getIsTitleKey() != null && original.getIsTitleKey() == 1;
        boolean nowTitleKey = param.getIsTitleKey();
        if (wasTitleKey != nowTitleKey) {
            return true;
        }
        if (!nowTitleKey) {
            return false;
        }
        var datasource = param.getDatasource();
        var newDatasourceId = datasource != null ? datasource.getDatasourceId() : null;
        var newColumnName = datasource != null ? datasource.getDatasourceColumnName() : null;
        return !StringUtils.equals(original.getDatasourceId(), newDatasourceId)
                        || !StringUtils.equals(original.getDatasourceColumnName(), newColumnName);
    }

    private void buildEntityNodes(String ontologyIdentifier, boolean titleKeyChanged) {
        var primaryProperty = getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier)
                .eq(OntologyProperty::getIsPrimaryKey, 1));

        var titleProperty = getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier)
                .eq(OntologyProperty::getIsTitleKey, 1));

        var titleColumn = "";
        if (titleProperty != null
                && primaryProperty != null
                && StringUtils.equals(titleProperty.getDatasourceSchema(), primaryProperty.getDatasourceSchema())
                && StringUtils.equals(titleProperty.getDatasourceId(), primaryProperty.getDatasourceId())) {
            titleColumn = titleProperty.getDatasourceColumnName();
        }

        var anyNode = entityService.findOneByOntologyUniqIdentifier(ontologyIdentifier);
        //主键未创建，不需要生成实体节点
        if (primaryProperty == null && anyNode == null) {
            return;
        }
        //新增主键数据源，且不存在实体节点
        else if (primaryProperty != null && anyNode == null) {
            if (StringUtils.isNotEmpty(primaryProperty.getDatasourceId())
                    && StringUtils.isNotEmpty(primaryProperty.getDatasourceSchema())) {
                entityService.syncNodes(ontologyIdentifier, primaryProperty.getDatasourceSchema(), primaryProperty.getDatasourceId(), primaryProperty.getDatasourceColumnName(), titleColumn);
            }
        }
        //主键字段设置为false
        else if (primaryProperty == null && anyNode != null) {
            entityService.deleteNodesAndRelationsByOntologyId(ontologyIdentifier);
        } else if (primaryProperty != null && anyNode != null) {
            if (StringUtils.isNotEmpty(primaryProperty.getDatasourceId())) {
                //主键数据源发生了变更
                if (!primaryProperty.getDatasourceId().equals(anyNode.getTableName())) {
                    entityService.deleteNodesAndRelationsByOntologyId(ontologyIdentifier);
                    entityService.syncNodes(ontologyIdentifier, primaryProperty.getDatasourceSchema(), primaryProperty.getDatasourceId(), primaryProperty.getDatasourceColumnName(), titleColumn);
                }
                //仅名称键变更时同步 displayName，避免普通属性更新触发全量 query
                else if (titleKeyChanged) {
                    entityService.syncNodes(ontologyIdentifier, primaryProperty.getDatasourceSchema(), primaryProperty.getDatasourceId(), primaryProperty.getDatasourceColumnName(), titleColumn);
                }
            }
            //主键数据源取消设置
            else {
                entityService.deleteNodesAndRelationsByOntologyId(ontologyIdentifier);
            }
        }
    }

    /** 能解析为JSON对象时按schema校验（业务报错回传前端）；解析不了不强制格式，原样存储 */
    private void validateMetadataIfPossible(String metadata, JsonNode schema) {
        if (metadata == null) {
            return;
        }
        JsonNode node;
        try {
            node = jsonMapper.readTree(metadata);
        } catch (Exception e) {
            return;
        }
        if (node == null || !node.isObject()) {
            return;
        }
        PreconditionUtils.checkNotNull(schema, "当前对象未定义元数据schema，不能设置元数据", HttpStatus.BAD_REQUEST);
        validateMetadataAgainstSchema(node, schema, "");
    }

    private void validateMetadataAgainstSchema(JsonNode metadata, JsonNode schema, String path) {
        if (metadata.isObject()) {
            PreconditionUtils.checkArgument(schema.isObject(),
                    "元数据schema不匹配，期望对象类型，路径：" + path, HttpStatus.BAD_REQUEST);
            var metadataObj = (ObjectNode) metadata;
            var schemaObj = (ObjectNode) schema;
            var fieldNames = metadataObj.fieldNames();
            while (fieldNames.hasNext()) {
                var fieldName = fieldNames.next();
                var childPath = path.isEmpty() ? fieldName : path + "/" + fieldName;
                var childMetadata = metadataObj.get(fieldName);
                var childSchema = schemaObj.get(fieldName);
                // schema 中不存在的字段直接放行，不再强制 metadata 键与 schema 对齐
                if (childSchema != null && childMetadata.isObject()) {
                    validateMetadataAgainstSchema(childMetadata, childSchema, childPath);
                }
            }
        }
    }

    private String resolveSchemaName(String ontologyUniqueIdentifier) {
        var meta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, ontologyUniqueIdentifier));
        PreconditionUtils.checkNotNull(meta, "对象不存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkNotNull(meta.getOntologySpaceId(), "对象未关联空间", HttpStatus.BAD_REQUEST);
        var space = spaceMapper.selectById(meta.getOntologySpaceId());
        PreconditionUtils.checkNotNull(space, "对象空间不存在", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(StringUtils.isNotEmpty(space.getApiName()),
                "对象空间apiName为空", HttpStatus.BAD_REQUEST);
        return space.getApiName();
    }

    /** 存储分组对应的实体表名：主分组即主表，其余分组以主表名为前缀，避免不同对象的同名分组建到同一张表上。 */
    private String groupTableName(String mainTableName, String storageGroup) {
        return PrimaryKeyDdl.entityTableName(mainTableName, storageGroup);
    }

    private AutoBindDatasourceResultVO.BlockedItem autoBindBlockedItem(OntologyProperty prop, String storageGroup, String tableName,
                                                                      String actualType, String expectedType, String reason) {
        return AutoBindDatasourceResultVO.BlockedItem.builder()
                .propertyApiName(prop.getApiName())
                .propertyDisplayName(prop.getDisplayName())
                .storageGroup(storageGroup)
                .tableName(tableName)
                .columnName(prop.getApiName())
                .actualColumnType(actualType)
                .expectedColumnType(expectedType)
                .reason(reason)
                .build();
    }

    private AutoBindDatasourceResultVO autoBindResult(int boundCount, int totalBoundCount, List<AutoBindDatasourceResultVO.BlockedItem> blockedItems, String message) {
        return AutoBindDatasourceResultVO.builder()
                .boundCount(boundCount)
                .totalBoundCount(totalBoundCount)
                .blockedItems(blockedItems)
                .message(message)
                .build();
    }

    /**
     * 对象下已关联数据源的属性总数（含本次新关联），判定口径与未绑定属性筛选互补：
     * datasourceId与datasourceColumnName都非空才算已关联。
     */
    private int autoBindBoundTotal(List<OntologyProperty> props) {
        if (CollectionUtils.isEmpty(props)) {
            return 0;
        }
        return (int) props.stream()
                .filter(p -> StringUtils.isNotEmpty(p.getDatasourceId()) && StringUtils.isNotEmpty(p.getDatasourceColumnName()))
                .count();
    }

    private String autoBindMessage(int boundCount, int totalBoundCount, List<AutoBindDatasourceResultVO.BlockedItem> blockedItems) {
        var message = "本次新关联 " + boundCount + " 个属性，共 " + totalBoundCount + " 个属性已关联数据源";
        if (CollectionUtils.isEmpty(blockedItems)) {
            return message;
        }
        var names = blockedItems.stream()
                .map(AutoBindDatasourceResultVO.BlockedItem::getPropertyApiName)
                .collect(Collectors.joining("、"));
        return message + "，" + blockedItems.size() + " 个属性未关联数据源：" + names;
    }

    private boolean isColumnTypeEquivalent(String actualType, String expectedType) {
        var actualFamily = PrimaryKeyDdl.pgTypeFamily(actualType);
        return actualFamily != null && actualFamily.equals(PrimaryKeyDdl.pgTypeFamily(expectedType));
    }

}
