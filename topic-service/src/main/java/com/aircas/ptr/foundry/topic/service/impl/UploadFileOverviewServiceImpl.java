package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.ExtractProgressEnum;
import com.aircas.ptr.foundry.topic.model.enums.UploadFileOverviewTypeEnum;
import com.aircas.ptr.foundry.topic.model.param.UploadFileOverviewCreateParam;
import com.aircas.ptr.foundry.topic.model.param.UploadFileOverviewUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.po.UploadFileOverview;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileOverviewStatVO;
import com.aircas.ptr.foundry.topic.repository.UploadFileMapper;
import com.aircas.ptr.foundry.topic.repository.UploadFileOverviewMapper;
import com.aircas.ptr.foundry.topic.service.UploadFileOverviewService;
import com.aircas.ptr.foundry.topic.service.support.ExtractListSupport;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;

@Service
public class UploadFileOverviewServiceImpl extends ServiceImpl<UploadFileOverviewMapper, UploadFileOverview>
        implements UploadFileOverviewService {

    @Resource
    private UploadFileMapper uploadFileMapper;

    @Transactional
    @Override
    public Long create(UploadFileOverviewCreateParam param) {
        requireFile(param.getFileId());
        ExtractListSupport.check(param.getExtractList());
        UploadFileOverview overview = UploadFileOverview.builder()
                .fileId(param.getFileId())
                .fileTotal(param.getFileTotal())
                .extractList(param.getExtractList())
                .targetCount(param.getTargetCount())
                .implicitRelation(param.getImplicitRelation())
                .creator(StringUtils.isBlank(param.getCreator()) ? "admin" : param.getCreator().trim())
                .build();
        save(overview);
        return overview.getId();
    }

    @Transactional
    @Override
    public void update(UploadFileOverviewUpdateParam param) {
        UploadFileOverview overview = getById(param.getId());
        PreconditionUtils.checkNotNull(overview, "文件总览统计不存在", HttpStatus.BAD_REQUEST);
        requireFile(param.getFileId());
        ExtractListSupport.check(param.getExtractList());
        overview.setFileId(param.getFileId());
        overview.setFileTotal(param.getFileTotal());
        overview.setExtractList(param.getExtractList());
        overview.setTargetCount(param.getTargetCount());
        overview.setImplicitRelation(param.getImplicitRelation());
        updateById(overview);
    }

    @Override
    public List<UploadFileOverviewStatVO> listStats() {
        int extracting = 0;
        int finished = 0;
        int failed = 0;
        List<UploadFile> files = uploadFileMapper.selectList(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .select(UploadFile::getId, UploadFile::getExtractProgress, UploadFile::getUploader, UploadFile::getCreateTime)
                .orderByDesc(UploadFile::getId));
        String creator = files.isEmpty() ? null : files.get(0).getUploader();
        Date createTime = files.isEmpty() ? null : files.get(0).getCreateTime();
        for (UploadFile file : files) {
            Integer progress = file.getExtractProgress();
            if (progress == null) {
                continue;
            }
            if (progress == ExtractProgressEnum.EXTRACTING.getCode()) {
                extracting++;
            } else if (progress == ExtractProgressEnum.FINISHED.getCode()) {
                finished++;
            } else if (progress == ExtractProgressEnum.FAILED.getCode()) {
                failed++;
            }
        }
        int total = files.size();
        return List.of(
                stat(UploadFileOverviewTypeEnum.FILE_TOTAL, total, null, creator, createTime),
                stat(UploadFileOverviewTypeEnum.EXTRACTING, extracting, proportion(extracting, total), creator, createTime),
                stat(UploadFileOverviewTypeEnum.FINISHED, finished, proportion(finished, total), creator, createTime),
                stat(UploadFileOverviewTypeEnum.FAILED, failed, proportion(failed, total), creator, createTime),
                stat(UploadFileOverviewTypeEnum.TARGET, 0, null, creator, createTime));
    }

    private UploadFileOverviewStatVO stat(UploadFileOverviewTypeEnum type, int quantity, BigDecimal progress,
                                          String creator, Date createTime) {
        return UploadFileOverviewStatVO.builder()
                .type(String.valueOf(type.getCode()))
                .name(type.getLabel())
                .quantity(quantity)
                .progress(progress)
                .creator(creator)
                .createTime(createTime)
                .build();
    }

    private BigDecimal proportion(int quantity, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(quantity).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }

    private void requireFile(Long fileId) {
        UploadFile file = uploadFileMapper.selectOne(new LambdaQueryWrapper<UploadFile>()
                .eq(UploadFile::getId, fileId)
                .eq(UploadFile::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(file, "文件不存在", HttpStatus.BAD_REQUEST);
    }
}
