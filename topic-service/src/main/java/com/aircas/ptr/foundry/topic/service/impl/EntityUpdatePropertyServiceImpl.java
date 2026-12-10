package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam.Property;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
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
    private ObjectMapper objectMapper;

    @Override
    public void updateProperty(EntityUpdatePropertyParam param) {
        requireFile(param.getFileId());
        List<Property> properties = normalize(param.getProperties());
        Map<String, List<Property>> groups = group(properties);
        String batchId = UUID.randomUUID().toString().replace("-", "");
        Map<Property, Long> rowIds = new IdentityHashMap<>();
        for (Property property : properties) {
            EntityUpdateProperty row = EntityUpdateProperty.builder()
                    .fileId(param.getFileId())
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
                    .modified(property.getModified())
                    .start(property.getStart())
                    .end(property.getEnd())
                    .success(0)
                    .build();
            save(row);
            rowIds.put(property, row.getId());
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
