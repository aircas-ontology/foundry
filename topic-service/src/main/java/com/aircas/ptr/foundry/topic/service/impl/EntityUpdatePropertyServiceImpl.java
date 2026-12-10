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

    @Override
    public void updateProperty(EntityUpdatePropertyParam param) {
        requireFile(param.getFileId());
        List<Property> properties = normalize(param.getProperties());
        Map<String, List<Property>> groups = group(properties);
        String batchId = UUID.randomUUID().toString().replace("-", "");
        Map<Property, Long> rowIds = new IdentityHashMap<>();
        for (Property property : properties) {
            EntityPropertyRecord record = findRecord(param.getFileId(), property);
            EntityUpdateProperty row = EntityUpdateProperty.builder()
                    .fileId(param.getFileId())
                    .recordId(record == null ? null : record.getId())
                    .batchId(batchId)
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
                    .modified(MODIFIED)
                    .start(property.getStart())
                    .end(property.getEnd())
                    .success(0)
                    .build();
            save(row);
            rowIds.put(property, row.getId());
            if (record != null) {
                entityPropertyRecordMapper.update(null, new LambdaUpdateWrapper<EntityPropertyRecord>()
                        .eq(EntityPropertyRecord::getId, record.getId())
                        .set(EntityPropertyRecord::getModified, MODIFIED));
            }
        }
        for (List<Property> group : groups.values()) {
            List<Long> ids = group.stream().map(rowIds::get).toList();
            Property first = group.get(0);
            ontologyEntityPropertyClient.updateProperty(first.getDataPrimaryKey(), first.getEntityPrimaryKey(),
                    first.getStorageGroup(), first.getOntologyIdentifier(), group);
            update(new LambdaUpdateWrapper<EntityUpdateProperty>()
                    .in(EntityUpdateProperty::getId, ids)
                    .set(EntityUpdateProperty::getSuccess, 1));
        }
    }

    @Override
    public List<EntityPropertyTraceVO> trace(Long fileId) {
        requireFile(fileId);
        List<EntityPropertyRecord> records = entityPropertyRecordMapper.selectList(new LambdaQueryWrapper<EntityPropertyRecord>()
                .eq(EntityPropertyRecord::getFileId, fileId)
                .orderByAsc(EntityPropertyRecord::getId));
        Map<Long, EntityPropertyRecord> recordsById = new LinkedHashMap<>();
        Map<String, EntityPropertyRecord> recordsByKey = new LinkedHashMap<>();
        for (EntityPropertyRecord record : records) {
            recordsById.put(record.getId(), record);
            recordsByKey.putIfAbsent(recordKey(record.getDataPrimaryKey(), record.getEntityPrimaryKey(),
                    record.getStorageGroup(), record.getOntologyUniqueIdentifier(), record.getPropertyApiName()), record);
        }
        List<EntityUpdateProperty> histories = list(new LambdaQueryWrapper<EntityUpdateProperty>()
                .eq(EntityUpdateProperty::getFileId, fileId)
                .eq(EntityUpdateProperty::getSuccess, 1)
                .orderByDesc(EntityUpdateProperty::getId));
        Map<Long, EntityUpdateProperty> latestByRecord = new LinkedHashMap<>();
        Map<String, EntityUpdateProperty> latestUnmatched = new LinkedHashMap<>();
        for (EntityUpdateProperty history : histories) {
            EntityPropertyRecord record = recordsById.get(history.getRecordId());
            if (record == null) {
                record = recordsByKey.get(recordKey(history.getDataPrimaryKey(), history.getEntityPrimaryKey(),
                        history.getStorageGroup(), history.getOntologyIdentifier(), history.getPropertyApiName()));
            }
            if (record != null) {
                latestByRecord.putIfAbsent(record.getId(), history);
                continue;
            }
            latestUnmatched.putIfAbsent(recordKey(history.getDataPrimaryKey(), history.getEntityPrimaryKey(),
                    history.getStorageGroup(), history.getOntologyIdentifier(), history.getPropertyApiName()), history);
        }
        List<EntityPropertyTraceVO> result = new ArrayList<>();
        for (EntityPropertyRecord record : records) {
            EntityUpdateProperty history = latestByRecord.get(record.getId());
            if (history == null) {
                continue;
            }
            result.add(toTrace(record, history));
        }
        for (EntityUpdateProperty history : latestUnmatched.values()) {
            result.add(toTrace(null, history));
        }
        return result;
    }

    private EntityPropertyRecord findRecord(Long fileId, Property property) {
        EntityPropertyRecord matched = entityPropertyRecordMapper.selectOne(new LambdaQueryWrapper<EntityPropertyRecord>()
                .eq(EntityPropertyRecord::getFileId, fileId)
                .eq(EntityPropertyRecord::getDataPrimaryKey, property.getDataPrimaryKey())
                .eq(EntityPropertyRecord::getEntityPrimaryKey, property.getEntityPrimaryKey())
                .eq(EntityPropertyRecord::getStorageGroup, property.getStorageGroup())
                .eq(EntityPropertyRecord::getOntologyUniqueIdentifier, property.getOntologyIdentifier())
                .eq(EntityPropertyRecord::getPropertyApiName, property.getPropertyApiName())
                .orderByAsc(EntityPropertyRecord::getId)
                .last("LIMIT 1"));
        if (matched != null) {
            return matched;
        }
        Long candidate = property.getRecordId() != null ? property.getRecordId() : property.getId();
        if (candidate == null) {
            return null;
        }
        return entityPropertyRecordMapper.selectOne(new LambdaQueryWrapper<EntityPropertyRecord>()
                .eq(EntityPropertyRecord::getId, candidate)
                .eq(EntityPropertyRecord::getFileId, fileId)
                .last("LIMIT 1"));
    }

    private EntityPropertyTraceVO toTrace(EntityPropertyRecord record, EntityUpdateProperty history) {
        String oldValue = record == null ? null : record.getPropertyValue();
        String newValue = history.getPropertyValue();
        if (record == null) {
            return EntityPropertyTraceVO.builder()
                    .fileId(history.getFileId())
                    .entityPrimaryKey(history.getEntityPrimaryKey())
                    .ontologyUniqueIdentifier(history.getOntologyIdentifier())
                    .dataPrimaryKey(history.getDataPrimaryKey())
                    .storageGroup(history.getStorageGroup())
                    .propertyApiName(history.getPropertyApiName())
                    .propertyDisplayName(history.getPropertyDisplayName())
                    .propertyUniqIdentifier(history.getPropertyUniqIdentifier())
                    .propertyValue(oldValue)
                    .oldValue(oldValue)
                    .newValue(newValue)
                    .categoryId(history.getCategoryId())
                    .metadata(history.getMetadata())
                    .modified(history.getModified())
                    .start(history.getStart())
                    .end(history.getEnd())
                    .build();
        }
        return EntityPropertyTraceVO.builder()
                .id(record.getId())
                .fileId(record.getFileId())
                .entityPrimaryKey(record.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(record.getOntologyUniqueIdentifier())
                .dataPrimaryKey(record.getDataPrimaryKey())
                .storageGroup(record.getStorageGroup())
                .propertyApiName(record.getPropertyApiName())
                .propertyDisplayName(record.getPropertyDisplayName())
                .propertyUniqIdentifier(record.getPropertyUniqIdentifier())
                .propertyValue(oldValue)
                .oldValue(oldValue)
                .newValue(newValue)
                .categoryId(record.getCategoryId())
                .metadata(record.getMetadata())
                .modified(record.getModified())
                .start(record.getStart())
                .end(record.getEnd())
                .build();
    }

    private String recordKey(String dataPrimaryKey, String entityPrimaryKey, String storageGroup,
                             String ontologyIdentifier, String propertyApiName) {
        return StringUtils.trimToEmpty(dataPrimaryKey) + "\n"
                + StringUtils.trimToEmpty(entityPrimaryKey) + "\n"
                + StringUtils.trimToEmpty(storageGroup) + "\n"
                + StringUtils.trimToEmpty(ontologyIdentifier) + "\n"
                + StringUtils.trimToEmpty(propertyApiName);
    }

    private void requireFile(Long fileId) {
        UploadFile file = uploadFileMapper.selectOne(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getId, fileId)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(file, "文件不存在", HttpStatus.BAD_REQUEST);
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
