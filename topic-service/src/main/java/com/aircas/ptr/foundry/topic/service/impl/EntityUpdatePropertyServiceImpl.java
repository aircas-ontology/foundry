package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam.Property;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyTraceVO;
import com.aircas.ptr.foundry.topic.repository.EntityPropertyRecordMapper;
import com.aircas.ptr.foundry.topic.repository.EntityUpdatePropertyMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.aircas.ptr.foundry.topic.service.EntityUpdatePropertyService;
import com.aircas.ptr.foundry.topic.service.support.OntologyEntityPropertyClient;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EntityUpdatePropertyServiceImpl extends ServiceImpl<EntityUpdatePropertyMapper, EntityUpdateProperty>
        implements EntityUpdatePropertyService {

    @Resource
    private OntologyEntityPropertyClient ontologyEntityPropertyClient;

    @Resource
    private UploadFileMapper uploadFileMapper;

    @Resource
    private EntityPropertyRecordMapper entityPropertyRecordMapper;

    @Resource
    private ObjectMapper objectMapper;

    private static final int MODIFIED = 1;
    private static final int UNMODIFIED = 0;

    @Override
    public void updateProperty(EntityUpdatePropertyParam param) {
        requireFile(param.getFileId());
        List<Property> properties = normalize(param.getProperties());
        List<EntityPropertyRecord> records = listRecords(param.getFileId());
        Map<Long, EntityPropertyRecord> recordsById = new LinkedHashMap<>();
        for (EntityPropertyRecord record : records) {
            recordsById.put(record.getId(), record);
        }
        Map<String, List<Property>> groups = group(properties);
        String batchId = UUID.randomUUID().toString().replace("-", "");
        Map<Property, Long> rowIds = new IdentityHashMap<>();
        Map<Property, Long> recordIds = new IdentityHashMap<>();
        Map<Long, Integer> recordModified = new LinkedHashMap<>();
        for (Property property : properties) {
            EntityPropertyRecord record = resolveRecord(property, recordsById, records);
            Long recordId = record == null ? null : record.getId();
            int modified = modifiedFlag(record, property);
            EntityUpdateProperty row = EntityUpdateProperty.builder()
                    .fileId(param.getFileId())
                    .batchId(batchId)
                    .recordId(recordId)
                    .dataPrimaryKey(property.getDataPrimaryKey())
                    .entityPrimaryKey(property.getEntityPrimaryKey())
                    .storageGroup(property.getStorageGroup())
                    .ontologyIdentifier(property.getOntologyIdentifier())
                    .propertyApiName(property.getPropertyApiName())
                    .propertyDisplayName(StringUtils.trimToNull(property.getPropertyDisplayName()))
                    .propertyUniqIdentifier(StringUtils.trimToNull(property.getPropertyUniqIdentifier()))
                    .propertyValue(propertyText(property.getPropertyValue()))
                    .categoryId(property.getCategoryId())
                    .metadata(StringUtils.trimToNull(property.getMetadata()))
                    .modified(modified)
                    .start(property.getStart())
                    .end(property.getEnd())
                    .success(0)
                    .build();
            save(row);
            rowIds.put(property, row.getId());
            if (recordId != null) {
                recordIds.put(property, recordId);
                recordModified.put(recordId, modified);
            }
        }
        for (List<Property> group : groups.values()) {
            List<Long> ids = group.stream().map(rowIds::get).toList();
            List<Long> linkedRecordIds = group.stream().map(recordIds::get).filter(id -> id != null).distinct().toList();
            Property first = group.get(0);
            ontologyEntityPropertyClient.updateProperty(first.getDataPrimaryKey(), first.getEntityPrimaryKey(),
                    first.getStorageGroup(), first.getOntologyIdentifier(), group);
            update(new LambdaUpdateWrapper<EntityUpdateProperty>()
                    .in(EntityUpdateProperty::getId, ids)
                    .set(EntityUpdateProperty::getSuccess, 1));
            markRecords(linkedRecordIds, recordModified);
        }
    }

    private int modifiedFlag(EntityPropertyRecord record, Property property) {
        if (record == null) {
            return UNMODIFIED;
        }
        String current = comparable(propertyText(property.getPropertyValue()));
        String original = comparable(record.getPropertyValue());
        return current.equals(original) ? UNMODIFIED : MODIFIED;
    }

    private String comparable(String text) {
        String value = StringUtils.trimToEmpty(text);
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            try {
                String plain = objectMapper.readValue(value, String.class);
                return StringUtils.trimToEmpty(plain);
            } catch (Exception ignored) {
                return value;
            }
        }
        return value;
    }

    private void markRecords(List<Long> recordIds, Map<Long, Integer> recordModified) {
        List<Long> changed = recordIds.stream().filter(id -> Integer.valueOf(MODIFIED).equals(recordModified.get(id))).toList();
        List<Long> unchanged = recordIds.stream().filter(id -> !changed.contains(id)).toList();
        updateRecordModified(changed, MODIFIED);
        updateRecordModified(unchanged, UNMODIFIED);
    }

    private void updateRecordModified(List<Long> recordIds, int modified) {
        if (recordIds.isEmpty()) {
            return;
        }
        entityPropertyRecordMapper.update(null, new LambdaUpdateWrapper<EntityPropertyRecord>()
                .in(EntityPropertyRecord::getId, recordIds)
                .set(EntityPropertyRecord::getModified, modified));
    }

    @Override
    public List<EntityPropertyTraceVO> listTrace(Long fileId) {
        UploadFile file = requireFile(fileId);
        List<EntityPropertyRecord> records = listRecords(fileId);
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Long, EntityPropertyRecord> recordsById = new LinkedHashMap<>();
        for (EntityPropertyRecord record : records) {
            recordsById.put(record.getId(), record);
        }
        List<EntityUpdateProperty> histories = list(new LambdaQueryWrapper<EntityUpdateProperty>()
                .eq(EntityUpdateProperty::getFileId, fileId)
                .eq(EntityUpdateProperty::getSuccess, 1)
                .orderByAsc(EntityUpdateProperty::getId));
        Map<Long, EntityUpdateProperty> latestByRecord = new LinkedHashMap<>();
        for (EntityUpdateProperty history : histories) {
            EntityPropertyRecord record = recordsById.get(history.getRecordId());
            if (record == null) {
                record = matchRecord(records, history.getEntityPrimaryKey(), history.getOntologyIdentifier(),
                        history.getPropertyApiName(), history.getDataPrimaryKey(), history.getStorageGroup());
            }
            if (record != null) {
                latestByRecord.put(record.getId(), history);
            }
        }
        List<EntityPropertyTraceVO> result = new ArrayList<>();
        for (EntityPropertyRecord record : records) {
            EntityUpdateProperty history = latestByRecord.get(record.getId());
            if (history == null) {
                continue;
            }
            result.add(toTrace(record, history, file.getContext()));
        }
        return result;
    }

    private List<EntityPropertyRecord> listRecords(Long fileId) {
        return entityPropertyRecordMapper.selectList(new LambdaQueryWrapper<EntityPropertyRecord>()
                .eq(EntityPropertyRecord::getFileId, fileId)
                .orderByAsc(EntityPropertyRecord::getId));
    }

    private EntityPropertyRecord resolveRecord(Property property, Map<Long, EntityPropertyRecord> recordsById,
                                               List<EntityPropertyRecord> records) {
        if (property.getRecordId() != null) {
            EntityPropertyRecord record = recordsById.get(property.getRecordId());
            if (record != null) {
                return record;
            }
        }
        return matchRecord(records, property.getEntityPrimaryKey(), property.getOntologyIdentifier(),
                property.getPropertyApiName(), property.getDataPrimaryKey(), property.getStorageGroup());
    }

    private EntityPropertyRecord matchRecord(List<EntityPropertyRecord> records, String entityPrimaryKey,
                                             String ontologyIdentifier, String propertyApiName,
                                             String dataPrimaryKey, String storageGroup) {
        EntityPropertyRecord matched = null;
        for (EntityPropertyRecord record : records) {
            if (!sameText(record.getEntityPrimaryKey(), entityPrimaryKey)
                    || !sameText(record.getOntologyUniqueIdentifier(), ontologyIdentifier)
                    || !sameText(record.getPropertyApiName(), propertyApiName)
                    || !sameWhenPresent(record.getDataPrimaryKey(), dataPrimaryKey)
                    || !sameWhenPresent(record.getStorageGroup(), storageGroup)) {
                continue;
            }
            if (matched == null || record.getId() < matched.getId()) {
                matched = record;
            }
        }
        return matched;
    }

    private boolean sameText(String left, String right) {
        return StringUtils.trimToEmpty(left).equals(StringUtils.trimToEmpty(right));
    }

    private boolean sameWhenPresent(String recordValue, String requestValue) {
        String stored = StringUtils.trimToEmpty(recordValue);
        if (stored.isEmpty()) {
            return true;
        }
        return stored.equals(StringUtils.trimToEmpty(requestValue));
    }

    private EntityPropertyTraceVO toTrace(EntityPropertyRecord record, EntityUpdateProperty history, String sourceText) {
        return EntityPropertyTraceVO.builder()
                .id(record.getId())
                .historyId(history.getId())
                .fileId(record.getFileId())
                .entityPrimaryKey(record.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(record.getOntologyUniqueIdentifier())
                .dataPrimaryKey(record.getDataPrimaryKey())
                .storageGroup(record.getStorageGroup())
                .propertyApiName(record.getPropertyApiName())
                .propertyDisplayName(record.getPropertyDisplayName())
                .propertyUniqIdentifier(record.getPropertyUniqIdentifier())
                .propertyValue(record.getPropertyValue())
                .newPropertyValue(history.getPropertyValue())
                .categoryId(record.getCategoryId())
                .metadata(record.getMetadata())
                .modified(record.getModified())
                .start(record.getStart())
                .end(record.getEnd())
                .createTime(record.getCreateTime())
                .updateTime(history.getCreateTime())
                .sourceText(sourceText)
                .build();
    }

    private UploadFile requireFile(Long fileId) {
        UploadFile file = uploadFileMapper.selectOne(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getId, fileId)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(file, "文件不存在", HttpStatus.BAD_REQUEST);
        return file;
    }

    private List<Property> normalize(List<Property> properties) {
        for (Property property : properties) {
            property.setDataPrimaryKey(property.getDataPrimaryKey().trim());
            property.setEntityPrimaryKey(property.getEntityPrimaryKey().trim());
            property.setStorageGroup(property.getStorageGroup().trim());
            property.setOntologyIdentifier(property.getOntologyIdentifier().trim());
            property.setPropertyApiName(property.getPropertyApiName().trim());
        }
        return properties;
    }

    private Map<String, List<Property>> group(List<Property> properties) {
        Map<String, List<Property>> groups = new LinkedHashMap<>();
        for (Property property : properties) {
            String key = property.getDataPrimaryKey() + "\n" + property.getEntityPrimaryKey()
                    + "\n" + property.getStorageGroup() + "\n" + property.getOntologyIdentifier();
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(property);
        }
        return groups;
    }

    private String propertyText(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return StringUtils.trimToNull(text);
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
