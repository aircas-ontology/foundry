package com.aircas.ptr.foundry.topic.service.support;

import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.ExtractProgressEnum;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.repository.EntityPropertyRecordMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.aircas.ptr.foundry.topic.service.support.TextExtractClient.ExtractGroup;
import com.aircas.ptr.foundry.topic.service.support.TextExtractClient.ExtractProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Slf4j
@Service
public class TextExtractService {

    @Resource
    private TextExtractClient textExtractClient;

    @Resource
    private EntityPropertyRecordMapper entityPropertyRecordMapper;

    @Resource
    private UploadFileMapper uploadFileMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private PlatformTransactionManager transactionManager;

    @Async
    public void extract(Long fileId, String text, Object entityPrimaryKey, String ontologyUniqueIdentifier) {
        try {
            log.info("调用文本抽取，fileId={}", fileId);
            List<ExtractGroup> groups = textExtractClient.extract(fileId, text, entityPrimaryKey, ontologyUniqueIdentifier);
            int count = groups == null ? 0 : groups.stream()
                    .mapToInt(group -> group.getList() == null ? 0 : group.getList().size())
                    .sum();
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> save(fileId, groups));
            updateProgress(fileId, ExtractProgressEnum.FINISHED.getCode());
            log.info("文本抽取完成，fileId={}，属性{}", fileId, count);
        } catch (RuntimeException ex) {
            log.warn("文本抽取失败，fileId={}", fileId, ex);
            updateProgress(fileId, ExtractProgressEnum.FAILED.getCode());
        }
    }

    private void updateProgress(Long fileId, int progress) {
        uploadFileMapper.update(null, new LambdaUpdateWrapper<UploadFile>()
                .eq(UploadFile::getId, fileId)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(UploadFile::getExtractProgress, progress));
    }

    private void save(Long fileId, List<ExtractGroup> groups) {
        if (groups == null) {
            return;
        }
        for (ExtractGroup group : groups) {
            if (group.getList() == null) {
                continue;
            }
            for (ExtractProperty property : group.getList()) {
                entityPropertyRecordMapper.insert(EntityPropertyRecord.builder()
                        .fileId(fileId)
                        .entityPrimaryKey(keyText(group.getEntityPrimaryKey()))
                        .ontologyUniqueIdentifier(StringUtils.trimToNull(group.getOntologyUniqueIdentifier()))
                        .dataPrimaryKey(keyText(group.getDataPrimaryKey()))
                        .storageGroup(StringUtils.trimToNull(group.getStorageGroup()))
                        .propertyApiName(StringUtils.trimToNull(property.getPropertyApiName()))
                        .propertyDisplayName(StringUtils.trimToNull(property.getPropertyDisplayName()))
                        .propertyUniqIdentifier(StringUtils.trimToNull(property.getPropertyUniqIdentifier()))
                        .propertyValue(propertyValue(property.getPropertyValue()))
                        .categoryId(property.getCategoryId())
                        .metadata(StringUtils.trimToNull(property.getMetadata()))
                        .modified(property.getModified())
                        .start(property.getStart())
                        .end(property.getEnd())
                        .build());
            }
        }
    }

    private String keyText(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private String propertyValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
