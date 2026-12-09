package com.aircas.ptr.foundry.ontology.converter;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.DateUtils;
import com.aircas.ptr.foundry.common.util.IdGenerator;
import com.aircas.ptr.foundry.ontology.model.document.EntityRelation;
import com.aircas.ptr.foundry.ontology.model.enums.OntologySourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.enums.VisibilityEnum;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.google.common.collect.Sets;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.stream.Collectors;

public class DataConverter {

    /**
     * metadata 入参兼容字符串与 JSON 对象，统一为存储用字符串，原样存储不强制 JSON 格式；
     * 空白/JSON null 视同未设置（更新时即清空）。
     */
    public static String normalizeMetadata(Object metadata, ObjectMapper mapper) {
        if (metadata == null) {
            return null;
        }
        String str;
        if (metadata instanceof String s) {
            str = s;
        } else {
            try {
                str = mapper.writeValueAsString(metadata);
            } catch (Exception e) {
                throw new BusinessException("metadata 序列化失败：" + e.getMessage(), HttpStatus.BAD_REQUEST);
            }
        }
        if (StringUtils.isBlank(str) || "null".equals(str.trim())) {
            return null;
        }
        return str;
    }

    public static EntityLinkPropertyVO convert(EntityRelation relation) {
        return EntityLinkPropertyVO.builder()
                .ontologyFrom(relation.getFrom().getOntologyUniqIdentifier())
                .ontologyTo(relation.getTo().getOntologyUniqIdentifier())
                .entityPrimaryKeyFrom(relation.getFrom().getPrimaryKey())
                .entityPrimaryKeyTo(relation.getTo().getPrimaryKey())
                .displayNameFrom(relation.getFrom().getDisplayName())
                .displayNameTo(relation.getTo().getDisplayName())
                .linkName(relation.getName())
                .linkUniqIdentifier(relation.getOntologyLinkId())
                .linkType(relation.getType())
                .entityNodeFrom(relation.getFrom().getId())
                .entityNodeTo(relation.getTo().getId())
                .startTime(relation.getStartTime())
                .endTime(relation.getEndTime())
                .visibilityWindows(relation.getTimeWindows())
                .status(relation.getStatus())
                .build();
    }


    public static OntologyLinkInfoVO convert(OntologyLinkGroup link, OntologyMeta from, OntologyMeta to) {
        return OntologyLinkInfoVO.builder()
                .name(link.getName())
                .uniqueIdentifier(link.getUniqueIdentifier())
                .ontologyUniqueIdentifierFrom(from.getUniqueIdentifier())
                .ontologyUniqueIdentifierTo(to.getUniqueIdentifier())
                .ontologyIconFrom(from.getIcon())
                .ontologyIconTO(to.getIcon())
                .ontologyNameFrom(from.getDisplayName())
                .ontologyNameTo(to.getDisplayName())
                .categoryId(link.getCategoryId())
                .apiName(link.getApiName())
                .description(link.getDescription())
                .build();
    }


    public static OntologyProperty convert(OntologyPropertyCreateParam param) {
        var datasource = param.getDatasource();
        var prop = OntologyProperty.builder()
                .uniqueIdentifier(IdGenerator.generateUUID())
                .status(Status.ENABLE.getValue())
                .propertyType(param.getDataType())
                .isTitleKey(param.getIsTitleKey() ? 1 : 0)
                .isPrimaryKey(param.getIsPrimaryKey() ? 1 : 0)
                .displayName(param.getDisplayName())
                .description(param.getDescription())
                .apiName(param.getApiName())
                .ontologyUniqueIdentifier(param.getOntologyIdentifier())
                .visibility(VisibilityEnum.NORMAL.getValue())
                .defaultValue(param.getDefaultValue())
                .storageGroup(param.getStorageGroup())
                .propertyCategoryId(param.getCategoryId())
                .build();
        if (datasource != null) {
            prop.setDatasourceId(datasource.getDatasourceId())
                    .setDatasourceSchema(datasource.getSchemaName())
                    .setDatasourceColumnName(datasource.getDatasourceColumnName());
        }
        return prop;
    }

    public static OntologyPropertyDetailVO convert(OntologyProperty p) {
        return OntologyPropertyDetailVO.builder()
                .apiName(p.getApiName())
                .datasourceColumnName(p.getDatasourceColumnName())
                .datasourceId(p.getDatasourceId())
                .description(p.getDescription())
                .displayName(p.getDisplayName())
                .isPrimaryKey(p.getIsPrimaryKey() == 1)
                .isTitleKey(p.getIsTitleKey() == 1)
                .propertyType(p.getPropertyType())
                .uniqueIdentifier(p.getUniqueIdentifier())
                .ontologyUniqueIdentifier(p.getOntologyUniqueIdentifier())
                .defaultValue(p.getDefaultValue())
                .storageGroup(p.getStorageGroup())
                .categoryId(p.getPropertyCategoryId())
                .metadata(p.getMetadata())
                .build();
    }

    public static OntologyPropertyInfoVO convertToPropertyInfoVO(OntologyProperty p) {
        return OntologyPropertyInfoVO.builder()
                .description(p.getDescription())
                .displayName(p.getDisplayName())
                .isPrimaryKey(p.getIsPrimaryKey() == 1)
                .isTitleKey(p.getIsTitleKey() == 1)
                .uniqueIdentifier(p.getUniqueIdentifier())
                .ontologyUniqueIdentifier(p.getOntologyUniqueIdentifier())
                .defaultValue(p.getDefaultValue())
                .storageGroup(p.getStorageGroup())
                .categoryId(p.getPropertyCategoryId())
                .metadata(p.getMetadata())
                .propertyType(p.getPropertyType())
                .apiName(p.getApiName())
                .build();
    }


    public static OntologyMetaInfoVO convert(OntologyMeta ontologyMeta) {
        return OntologyMetaInfoVO.builder()
                .uniqueIdentifier(ontologyMeta.getUniqueIdentifier())
                .apiName(ontologyMeta.getApiName())
                .createTime(ontologyMeta.getCreateTime())
                .updateTime(ontologyMeta.getUpdateTime())
                .latestQueryTime(ontologyMeta.getLatestQueryTime())
                .description(ontologyMeta.getDescription())
                .icon(ontologyMeta.getIcon())
                .metaGroupId(StringUtils.isEmpty(ontologyMeta.getMetaGroupId()) ? Sets.newHashSet() : Arrays.stream(ontologyMeta.getMetaGroupId().split(",")).collect(Collectors.toSet()))
                .displayName(ontologyMeta.getDisplayName())
                .spaceId(ontologyMeta.getOntologySpaceId())
                .ontologyCategoryId(ontologyMeta.getOntologyCategoryId())
                .parentOntologyUniqueIdentifier(ontologyMeta.getParentUniqueIdentifier())
                .source(ontologyMeta.getSource())
                .sourceName(OntologySourceEnum.nameOf(ontologyMeta.getSource()))
                .build();
    }


    public static Object convert2DataType(Object inputDataValue, OntologyDataTypeEnum targetDataType) {

        if (inputDataValue == null || targetDataType == null) {
            return null;
        }

        String valueStr = inputDataValue.toString().trim();

        switch (targetDataType) {
            case Timestamp:
                return parseTimestamp(valueStr);
            case Date:
                return parseDate(valueStr);
            case Float:
                return Float.parseFloat(valueStr);
            case Double:
                return Double.parseDouble(valueStr);
            case Int:
                return Integer.parseInt(valueStr);
            case Long:
                return Long.parseLong(valueStr);
            default:
                return inputDataValue; // 原样返回不支持的类型
        }
    }

    /**
     * 解析时间戳字符串，支持多种格式：
     * 1. yyyy-MM-dd HH:mm:ss
     * 2. yyyy-MM-dd HH:mm:ss.SSS
     * 3. ISO 8601 (yyyy-MM-dd'T'HH:mm:ss.SSSXXX)
     * 4. epoch 毫秒数字
     */
    private static Timestamp parseTimestamp(String valueStr) {
        // 尝试简单格式
        try {
            return DateUtils.convertToTimestamp(valueStr, "yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试带毫秒格式
        try {
            return DateUtils.convertToTimestamp(valueStr, "yyyy-MM-dd HH:mm:ss.SSS");
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试 ISO 8601 格式
        try {
            java.util.Date date = DateUtils.parseISO8601(valueStr);
            return new Timestamp(date.getTime());
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试 epoch 毫秒数
        try {
            long millis = Long.parseLong(valueStr);
            return new Timestamp(millis);
        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot parse as timestamp: " + valueStr, e);
        }
    }

    /**
     * 解析日期字符串，支持多种格式：
     * 1. yyyy-MM-dd
     * 2. yyyy-MM-dd HH:mm:ss (取日期部分)
     * 3. ISO 8601 日期格式 (取日期部分)
     * 4. epoch 毫秒数字
     */
    private static java.util.Date parseDate(String valueStr) {
        // 尝试简单日期格式
        try {
            return DateUtils.fromString2Date(valueStr, "yyyy-MM-dd");
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试带时间的日期格式
        try {
            java.util.Date date = DateUtils.fromString2Date(valueStr, "yyyy-MM-dd HH:mm:ss");
            String dateOnly = DateUtils.format(date, "yyyy-MM-dd");
            return DateUtils.fromString2Date(dateOnly, "yyyy-MM-dd");
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试 ISO 8601 格式（可能包含时间部分，取日期部分）
        try {
            java.util.Date date = DateUtils.parseISO8601(valueStr);
            String dateOnly = DateUtils.format(date, "yyyy-MM-dd");
            return DateUtils.fromString2Date(dateOnly, "yyyy-MM-dd");
        } catch (Exception e) {
            // 忽略，尝试下一种格式
        }
        
        // 尝试 epoch 毫秒数
        try {
            long millis = Long.parseLong(valueStr);
            java.util.Date date = new java.util.Date(millis);
            String dateOnly = DateUtils.format(date, "yyyy-MM-dd");
            return DateUtils.fromString2Date(dateOnly, "yyyy-MM-dd");
        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot parse as date: " + valueStr, e);
        }
    }


}
