package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.ExtractProgressEnum;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.param.*;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyRecordVO;
import com.aircas.ptr.foundry.topic.model.vo.RelationInstanceVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFilePageVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileVO;
import com.aircas.ptr.foundry.topic.repository.EntityPropertyRecordMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationCheckMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.aircas.ptr.foundry.topic.service.UploadFileService;
import com.aircas.ptr.foundry.topic.service.support.TextExtractService;
import com.aircas.ptr.foundry.topic.service.support.UploadFileContentReader;
import com.aircas.ptr.foundry.topic.service.support.UploadFileStorage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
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
    private ImplicitRelationMapper implicitRelationMapper;

    @Resource
    private ImplicitRelationCheckMapper implicitRelationCheckMapper;

    @Resource
    private EntityPropertyRecordMapper entityPropertyRecordMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Transactional
    @Override
    public Long create(MultipartFile file, UploadFileCreateParam param) {
        PreconditionUtils.checkArgument(file != null && !file.isEmpty(), "上传文件不能为空", HttpStatus.BAD_REQUEST);
        requireImplicitRelation(param.getImplicitRelationId());
        String fileName = originalFileName(file);
        PreconditionUtils.checkArgument(fileName.length() <= 256, "文件名称最长256个字符", HttpStatus.BAD_REQUEST);
        String fileType = fileType(fileName);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "_" + fileName;
        Path saved = null;
        try {
            saved = uploadFileStorage.save(file, storedName);
            String context = uploadFileContentReader.read(fileType, saved);
            UploadFile record = UploadFile.builder()
                    .fileName(fileName)
                    .fileType(fileType)
                    .ontologySpace(StringUtils.trimToNull(param.getOntologySpace()))
                    .ontologySpaceName(StringUtils.trimToNull(param.getOntologySpaceName()))
                    .uploadPath(saved.toString())
                    .fileUrl(StringUtils.trimToNull(param.getFileUrl()))
                    .implicitRelationId(param.getImplicitRelationId())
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
        PreconditionUtils.checkNotNull(file.getImplicitRelationId(), "隐含关系编号不能为空", HttpStatus.BAD_REQUEST);
        requireImplicitRelation(file.getImplicitRelationId());
        List<UploadFileExtractParam.Instance> instances = savedInstances(file.getImplicitRelationId());
        if (instances.isEmpty()) {
            log.warn("抽取失败，fileId={}，implicitRelationId={}，没有已保存的对象实例",
                    file.getId(), file.getImplicitRelationId());
        }
        PreconditionUtils.checkArgument(!instances.isEmpty(), "没有已保存的对象实例", HttpStatus.BAD_REQUEST);
        update(new LambdaUpdateWrapper<UploadFile>()
                .eq(UploadFile::getId, file.getId())
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(UploadFile::getExtractProgress, ExtractProgressEnum.EXTRACTING.getCode()));
        textExtractService.extract(file.getId(), file.getContext(), instances);
    }

    private void requireImplicitRelation(Long implicitRelationId) {
        ImplicitRelation relation = implicitRelationMapper.selectById(implicitRelationId);
        PreconditionUtils.checkNotNull(relation, "隐含关系不存在", HttpStatus.BAD_REQUEST);
    }

    private List<UploadFileExtractParam.Instance> savedInstances(Long implicitRelationId) {
        Map<String, UploadFileExtractParam.Instance> instances = new LinkedHashMap<>();
        List<ImplicitRelationCheck> checks = implicitRelationCheckMapper.selectList(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getImplicitRelationId, implicitRelationId)
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .eq(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.SAVED.getCode()));
        for (ImplicitRelationCheck check : checks) {
            addInstance(instances, check.getEntityPrimaryKeyFrom(), check.getOntologyFrom());
            addInstance(instances, check.getEntityPrimaryKeyTo(), check.getOntologyTo());
            for (RelationInstanceVO instance : readInstances(check.getInstanceList())) {
                addInstance(instances, instance.getEntityPrimaryKey(), instance.getOntologyUniqueIdentifier());
            }
        }
        return new ArrayList<>(instances.values());
    }

    private void addInstance(Map<String, UploadFileExtractParam.Instance> instances, String entityPrimaryKey, String ontologyUniqueIdentifier) {
        String entity = StringUtils.trimToEmpty(entityPrimaryKey);
        String ontology = StringUtils.trimToEmpty(ontologyUniqueIdentifier);
        if (entity.isEmpty() || ontology.isEmpty()) {
            return;
        }
        instances.putIfAbsent(entity + "|" + ontology, toExtractInstance(entity, ontology));
    }

    private UploadFileExtractParam.Instance toExtractInstance(String entityPrimaryKey, String ontologyUniqueIdentifier) {
        UploadFileExtractParam.Instance instance = new UploadFileExtractParam.Instance();
        instance.setEntityPrimaryKey(entityPrimaryKey.matches("\\d+") ? Long.valueOf(entityPrimaryKey) : entityPrimaryKey);
        instance.setOntologyUniqueIdentifier(ontologyUniqueIdentifier);
        return instance;
    }

    private List<RelationInstanceVO> readInstances(String instanceList) {
        if (StringUtils.isBlank(instanceList)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(instanceList, new TypeReference<List<RelationInstanceVO>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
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
                .uploader(file.getUploader())
                .createTime(file.getCreateTime())
                .extractTime(file.getExtractTime())
                .build();
    }

    private UploadFileDetailVO toDetailVO(UploadFile file) {
        return UploadFileDetailVO.builder()
                .id(file.getId())
                .fileName(file.getFileName())
                .fileUrl(file.getFileUrl())
                .implicitRelationId(file.getImplicitRelationId())
                .deleted(file.getDeleted())
                .instancePropertyList(listInstanceProperties(file.getId()))
                .build();
    }

    private List<EntityPropertyRecordVO> listInstanceProperties(Long fileId) {
        return entityPropertyRecordMapper.selectList(new LambdaQueryWrapper<EntityPropertyRecord>()
                        .eq(EntityPropertyRecord::getFileId, fileId)
                        .orderByAsc(EntityPropertyRecord::getId))
                .stream()
                .map(record -> EntityPropertyRecordVO.builder()
                        .id(record.getId())
                        .fileId(record.getFileId())
                        .entityPrimaryKey(record.getEntityPrimaryKey())
                        .ontologyUniqueIdentifier(record.getOntologyUniqueIdentifier())
                        .propertyApiName(record.getPropertyApiName())
                        .propertyDisplayName(record.getPropertyDisplayName())
                        .propertyUniqIdentifier(record.getPropertyUniqIdentifier())
                        .propertyValues(record.getPropertyValues())
                        .build())
                .toList();
    }
}
