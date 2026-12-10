package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordCreateParam;
import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyRecordVO;
import com.aircas.ptr.foundry.topic.repository.EntityPropertyRecordMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.aircas.ptr.foundry.topic.service.EntityPropertyRecordService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EntityPropertyRecordServiceImpl extends ServiceImpl<EntityPropertyRecordMapper, EntityPropertyRecord>
        implements EntityPropertyRecordService {

    @Resource
    private UploadFileMapper uploadFileMapper;

    @Transactional
    @Override
    public Long create(EntityPropertyRecordCreateParam param) {
        requireFile(param.getFileId());
        String entityPrimaryKey = keyText(param.getEntityPrimaryKey());
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(entityPrimaryKey), "实例主键不能为空", HttpStatus.BAD_REQUEST);
        String propertyValue = propertyValue(param.getPropertyValue());
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(propertyValue), "属性值不能为空", HttpStatus.BAD_REQUEST);
        EntityPropertyRecord record = EntityPropertyRecord.builder()
                .fileId(param.getFileId())
                .entityPrimaryKey(entityPrimaryKey)
                .ontologyUniqueIdentifier(param.getOntologyUniqueIdentifier().trim())
                .dataPrimaryKey(StringUtils.trimToNull(param.getDataPrimaryKey()))
                .storageGroup(StringUtils.trimToNull(param.getStorageGroup()))
                .propertyApiName(param.getPropertyApiName().trim())
                .propertyDisplayName(param.getPropertyDisplayName().trim())
                .propertyUniqIdentifier(param.getPropertyUniqIdentifier().trim())
                .propertyValue(propertyValue)
                .categoryId(param.getCategoryId())
                .metadata(StringUtils.trimToNull(param.getMetadata()))
                .modified(param.getModified())
                .start(param.getStart())
                .end(param.getEnd())
                .build();
        save(record);
        return record.getId();
    }

    @Transactional
    @Override
    public void update(EntityPropertyRecordUpdateParam param) {
        EntityPropertyRecord record = getById(param.getId());
        PreconditionUtils.checkNotNull(record, "实体属性记录不存在", HttpStatus.BAD_REQUEST);
        requireFile(param.getFileId());
        String entityPrimaryKey = keyText(param.getEntityPrimaryKey());
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(entityPrimaryKey), "实例主键不能为空", HttpStatus.BAD_REQUEST);
        String propertyValue = propertyValue(param.getPropertyValue());
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(propertyValue), "属性值不能为空", HttpStatus.BAD_REQUEST);
        record.setFileId(param.getFileId());
        record.setEntityPrimaryKey(entityPrimaryKey);
        record.setOntologyUniqueIdentifier(param.getOntologyUniqueIdentifier().trim());
        record.setDataPrimaryKey(StringUtils.trimToNull(param.getDataPrimaryKey()));
        record.setStorageGroup(StringUtils.trimToNull(param.getStorageGroup()));
        record.setPropertyApiName(param.getPropertyApiName().trim());
        record.setPropertyDisplayName(param.getPropertyDisplayName().trim());
        record.setPropertyUniqIdentifier(param.getPropertyUniqIdentifier().trim());
        record.setPropertyValue(propertyValue);
        record.setCategoryId(param.getCategoryId());
        record.setMetadata(StringUtils.trimToNull(param.getMetadata()));
        record.setModified(param.getModified());
        record.setStart(param.getStart());
        record.setEnd(param.getEnd());
        updateById(record);
    }

    @Override
    public List<EntityPropertyRecordVO> listRecords() {
        return list(new LambdaQueryWrapper<EntityPropertyRecord>().orderByAsc(EntityPropertyRecord::getId)).stream()
                .map(this::toVO)
                .toList();
    }

    private void requireFile(Long fileId) {
        UploadFile file = uploadFileMapper.selectOne(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getId, fileId)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(file, "文件不存在", HttpStatus.BAD_REQUEST);
    }

    private String keyText(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String text = node.asText().trim();
        return text.isEmpty() || "null".equals(text) ? null : text;
    }

    private String propertyValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return StringUtils.trimToNull(node.asText());
        }
        String text = node.toString();
        return StringUtils.trimToNull(text);
    }

    private EntityPropertyRecordVO toVO(EntityPropertyRecord record) {
        return EntityPropertyRecordVO.builder()
                .id(record.getId())
                .recordId(record.getId())
                .fileId(record.getFileId())
                .entityPrimaryKey(record.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(record.getOntologyUniqueIdentifier())
                .dataPrimaryKey(record.getDataPrimaryKey())
                .storageGroup(record.getStorageGroup())
                .propertyApiName(record.getPropertyApiName())
                .propertyDisplayName(record.getPropertyDisplayName())
                .propertyUniqIdentifier(record.getPropertyUniqIdentifier())
                .propertyValue(record.getPropertyValue())
                .categoryId(record.getCategoryId())
                .metadata(record.getMetadata())
                .modified(record.getModified())
                .start(record.getStart())
                .end(record.getEnd())
                .build();
    }
}
