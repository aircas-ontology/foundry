package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.*;
import com.aircas.ptr.foundry.topic.model.po.UploadFile;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFilePageVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UploadFileService extends IService<UploadFile> {

    Long create(MultipartFile file, UploadFileCreateParam param);

    void updateExtractProgress(UploadFileExtractProgressParam param);

    void extract(UploadFileExtractParam param);

    List<UploadFileVO> listFiles(UploadFileQueryParam param);

    IPage<UploadFilePageVO> pageFiles(UploadFilePageQueryParam param);

    void delete(Long id);

    UploadFileDetailVO get(Long id);
}
