package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.ExtractProgressEnum;
import com.aircas.ptr.foundry.topic.model.param.*;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyRecordVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFilePageVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileVO;
import com.aircas.ptr.foundry.topic.repository.EntityPropertyRecordMapper;
import com.aircas.ptr.foundry.topic.repository.EntityUpdatePropertyMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.aircas.ptr.foundry.topic.service.UploadFileService;
import com.aircas.ptr.foundry.topic.service.support.TextExtractService;
import com.aircas.ptr.foundry.topic.service.support.UploadFileContentReader;
import com.aircas.ptr.foundry.topic.service.support.UploadFileStorage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UploadFileServiceImpl extends ServiceImpl<UploadFileMapper, UploadFile> implements UploadFileService {

    private static final Set<String> FILE_TYPES = Set.of("txt", "doc", "docx", "pdf", "xlsx", "png", "jpg");

    @Resource
    private UploadFileStorage uploadFileStorage;

    @Resource
    private UploadFileContentReader uploadFileContentReader;

    @Resource
    private TextExtractService textExtractService;

    @Resource
    private EntityPropertyRecordMapper entityPropertyRecordMapper;

    @Resource
    private EntityUpdatePropertyMapper entityUpdatePropertyMapper;

    @Transactional
    @Override
    public Long create(MultipartFile file, UploadFileCreateParam param) {
        PreconditionUtils.checkArgument(file != null && !file.isEmpty(), "上传文件不能为空", HttpStatus.BAD_REQUEST);
        String entityPrimaryKey = param.getEntityPrimaryKey().trim();
        String ontologyUniqueIdentifier = param.getOntologyUniqueIdentifier().trim();
        String fileName = originalFileName(file);
        PreconditionUtils.checkArgument(fileName.length() <= 256, "文件名称最长256个字符", HttpStatus.BAD_REQUEST);
        String fileType = fileType(fileName);
        Path saved = null;
        try {
            saved = uploadFileStorage.save(file, fileName);
            String context = uploadFileContentReader.read(fileType, saved);
            UploadFile record = UploadFile.builder()
                    .fileName(fileName)
                    .fileType(fileType)
                    .ontologySpace(StringUtils.trimToNull(param.getOntologySpace()))
                    .ontologySpaceName(StringUtils.trimToNull(param.getOntologySpaceName()))
                    .uploadPath(saved.toString())
                    .fileUrl(uploadFileStorage.publicUrl(saved.getFileName().toString()))
                    .entityPrimaryKey(entityPrimaryKey)
                    .ontologyUniqueIdentifier(ontologyUniqueIdentifier)
                    .extractProgress(param.getExtractProgress() == null ? 0 : param.getExtractProgress())
                    .uploader(StringUtils.isBlank(param.getUploader()) ? "admin" : param.getUploader().trim())
                    .extractTime(param.getExtractTime())
                    .context(context)
                    .deleted(DeletedFlagEnum.NOT_DELETED.getCode())
                    .build();
            save(record);
            return record.getId();
        } catch (RuntimeException ex) {
            uploadFileStorage.deleteQuietly(saved);
            throw ex;
        }
    }

    private String originalFileName(MultipartFile file) {
        String original = file.getOriginalFilename();
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(original), "文件名称不能为空", HttpStatus.BAD_REQUEST);
        String name = Path.of(original).getFileName().toString().replaceAll("[\\\\/]", "_").trim();
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(name) && !".".equals(name) && !"..".equals(name),
                "文件名称不合法", HttpStatus.BAD_REQUEST);
        return name;
    }

    private String fileType(String fileName) {
        int dot = fileName.lastIndexOf('.');
        PreconditionUtils.checkArgument(dot > 0 && dot < fileName.length() - 1, "文件类型不能为空", HttpStatus.BAD_REQUEST);
        String type = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        PreconditionUtils.checkArgument(FILE_TYPES.contains(type),
                "文件类型只支持txt、doc、docx、pdf、xlsx、png、jpg", HttpStatus.BAD_REQUEST);
        return type;
    }

    @Override
    public void extract(UploadFileExtractParam param) {
        UploadFile file = requireFile(param.getFileId());
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(file.getContext()), "文件内容为空", HttpStatus.BAD_REQUEST);
        String entityPrimaryKey = StringUtils.trimToEmpty(file.getEntityPrimaryKey());
        String ontologyUniqueIdentifier = StringUtils.trimToEmpty(file.getOntologyUniqueIdentifier());
        PreconditionUtils.checkArgument(!entityPrimaryKey.isEmpty(), "实例主键不能为空", HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(!ontologyUniqueIdentifier.isEmpty(), "对象编号不能为空", HttpStatus.BAD_REQUEST);
        update(new LambdaUpdateWrapper<UploadFile>()
                .eq(UploadFile::getId, file.getId())
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(UploadFile::getExtractProgress, ExtractProgressEnum.EXTRACTING.getCode()));
        textExtractService.extract(file.getId(), file.getContext(), entityPrimaryKeyValue(entityPrimaryKey), ontologyUniqueIdentifier);
    }

    private Object entityPrimaryKeyValue(String entityPrimaryKey) {
        return entityPrimaryKey.matches("\\d+") ? Long.valueOf(entityPrimaryKey) : entityPrimaryKey;
    }

    @Override
    public List<UploadFileVO> listFiles(UploadFileQueryParam param) {
        String keyword = param == null ? "" : StringUtils.trimToEmpty(param.getKeyword());
        List<UploadFileVO> files = list(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .and(StringUtils.isNotBlank(keyword), w -> w
                        .like(UploadFile::getFileName, keyword)
                        .or().like(UploadFile::getOntologySpaceName, keyword)
                        .or().apply("cast(id as varchar) like {0}", "%" + keyword + "%"))
                .orderByDesc(UploadFile::getId))
                .stream()
                .map(this::toVO)
                .toList();
        return files;
    }

    @Override
    public IPage<UploadFilePageVO> pageFiles(UploadFilePageQueryParam param) {
        UploadFilePageQueryParam query = param == null ? new UploadFilePageQueryParam() : param;
        int pageNum = query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        String keyword = StringUtils.trimToEmpty(query.getKeyword());
        Page<UploadFile> page = page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .and(StringUtils.isNotBlank(keyword), w -> w
                        .like(UploadFile::getFileName, keyword)
                        .or().like(UploadFile::getOntologySpaceName, keyword)
                        .or().apply("cast(id as varchar) like {0}", "%" + keyword + "%"))
                .orderByDesc(UploadFile::getCreateTime)
                .orderByDesc(UploadFile::getId));
        Page<UploadFilePageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toPageVO).toList());
        return result;
    }

    @Transactional
    @Override
    public void delete(Long id) {
        requireFile(id);
        update(new LambdaUpdateWrapper<UploadFile>()
                .eq(UploadFile::getId, id)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(UploadFile::getDeleted, DeletedFlagEnum.DELETED.getCode()));
    }

    @Override
    public UploadFileDetailVO get(Long id) {
        return toDetailVO(requireFile(id));
    }

    private UploadFile requireFile(Long id) {
        UploadFile file = getOne(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getId, id)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(file, "文件不存在", HttpStatus.BAD_REQUEST);
        return file;
    }

    private UploadFileVO toVO(UploadFile file) {
        return UploadFileVO.builder()
                .id(file.getId())
                .fileName(file.getFileName())
                .fileType(file.getFileType())
                .ontologySpace(file.getOntologySpace())
                .ontologySpaceName(file.getOntologySpaceName())
                .uploadPath(file.getUploadPath())
                .fileUrl(file.getFileUrl())
                .entityPrimaryKey(file.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(file.getOntologyUniqueIdentifier())
                .extractProgress(file.getExtractProgress())
                .uploader(file.getUploader())
                .extractTime(file.getExtractTime())
                .deleted(file.getDeleted())
                .build();
    }

    private UploadFilePageVO toPageVO(UploadFile file) {
        return UploadFilePageVO.builder()
                .id(file.getId())
                .fileName(file.getFileName())
                .fileType(file.getFileType())
                .fileUrl(file.getFileUrl())
                .entityPrimaryKey(file.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(file.getOntologyUniqueIdentifier())
                .extractProgress(file.getExtractProgress())
                .uploader(file.getUploader())
                .createTime(file.getCreateTime())
                .extractTime(file.getExtractTime())
                .build();
    }

    private UploadFileDetailVO toDetailVO(UploadFile file) {
        List<EntityPropertyRecordVO> properties = listInstanceProperties(file.getId());
        return UploadFileDetailVO.builder()
                .id(file.getId())
                .fileName(file.getFileName())
                .fileUrl(file.getFileUrl())
                .entityPrimaryKey(file.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(file.getOntologyUniqueIdentifier())
                .deleted(file.getDeleted())
                .modified(fileModified(properties))
                .instancePropertyList(properties)
                .build();
    }

    private Integer fileModified(List<EntityPropertyRecordVO> properties) {
        for (EntityPropertyRecordVO property : properties) {
            if (Integer.valueOf(1).equals(property.getModified())) {
                return 1;
            }
        }
        return 0;
    }

    private List<EntityPropertyRecordVO> listInstanceProperties(Long fileId) {
        List<EntityPropertyRecordVO> history = listHistory(fileId);
        if (!history.isEmpty()) {
            return history;
        }
        return entityPropertyRecordMapper.selectList(new LambdaQueryWrapper<EntityPropertyRecord>()
                        .eq(EntityPropertyRecord::getFileId, fileId)
                        .orderByAsc(EntityPropertyRecord::getId))
                .stream()
                .map(record -> EntityPropertyRecordVO.builder()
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
                        .modified(modifiedFlag(record.getModified()))
                        .start(record.getStart())
                        .end(record.getEnd())
                        .build())
                .toList();
    }

    private List<EntityPropertyRecordVO> listHistory(Long fileId) {
        EntityUpdateProperty latest = entityUpdatePropertyMapper.selectOne(new LambdaQueryWrapper<EntityUpdateProperty>()
                .eq(EntityUpdateProperty::getFileId, fileId)
                .eq(EntityUpdateProperty::getSuccess, 1)
                .isNotNull(EntityUpdateProperty::getBatchId)
                .orderByDesc(EntityUpdateProperty::getId)
                .last("LIMIT 1"));
        if (latest == null) {
            return List.of();
        }
        return entityUpdatePropertyMapper.selectList(new LambdaQueryWrapper<EntityUpdateProperty>()
                        .eq(EntityUpdateProperty::getFileId, fileId)
                        .eq(EntityUpdateProperty::getBatchId, latest.getBatchId())
                        .orderByAsc(EntityUpdateProperty::getId))
                .stream()
                .map(this::historyToVO)
                .toList();
    }

    private Integer modifiedFlag(Integer modified) {
        return Integer.valueOf(1).equals(modified) ? 1 : 0;
    }

    private EntityPropertyRecordVO historyToVO(EntityUpdateProperty history) {
        return EntityPropertyRecordVO.builder()
                .id(history.getId())
                .recordId(history.getRecordId())
                .fileId(history.getFileId())
                .entityPrimaryKey(history.getEntityPrimaryKey())
                .ontologyUniqueIdentifier(history.getOntologyIdentifier())
                .dataPrimaryKey(history.getDataPrimaryKey())
                .storageGroup(history.getStorageGroup())
                .propertyApiName(history.getPropertyApiName())
                .propertyDisplayName(history.getPropertyDisplayName())
                .propertyUniqIdentifier(history.getPropertyUniqIdentifier())
                .propertyValue(history.getPropertyValue())
                .categoryId(history.getCategoryId())
                .metadata(history.getMetadata())
                .modified(modifiedFlag(history.getModified()))
                .start(history.getStart())
                .end(history.getEnd())
                .build();
    }
}
