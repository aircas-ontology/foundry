package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.param.*;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFilePageVO;
import com.aircas.ptr.foundry.topic.model.vo.UploadFileVO;
import com.aircas.ptr.foundry.topic.service.UploadFileService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "上传文件")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/upload-file")
public class UploadFileController {

    private final UploadFileService uploadFileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "创建上传文件")
    public RestResult<Long> create(@RequestParam("file") MultipartFile file,
                                   @Valid @ModelAttribute UploadFileCreateParam param) {
        return RestResult.ofData(uploadFileService.create(file, param));
    }

    @PostMapping(value = "/extract", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "抽取上传文件")
    public RestResult<Void> extract(@RequestBody @Valid UploadFileExtractParam param) {
        uploadFileService.extract(param);
        return RestResult.success();
    }

    @PutMapping
    @Operation(summary = "按文件编号更新抽取进度")
    public RestResult<Void> updateExtractProgress(@RequestBody @Valid UploadFileExtractProgressParam param) {
        uploadFileService.updateExtractProgress(param);
        return RestResult.success();
    }

    @GetMapping
    @Operation(summary = "按关键词查询未删除的上传文件")
    public RestResult<List<UploadFileVO>> list(@Valid UploadFileQueryParam param) {
        return RestResult.ofData(uploadFileService.listFiles(param));
    }

    @GetMapping("/page")
    @Operation(summary = "分页查询未删除的上传文件")
    public RestResult<IPage<UploadFilePageVO>> page(@Valid UploadFilePageQueryParam param) {
        return RestResult.ofData(uploadFileService.pageFiles(param));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除上传文件")
    public RestResult<Void> delete(@PathVariable Long id) {
        uploadFileService.delete(id);
        return RestResult.success();
    }

    @GetMapping("/{id}")
    @Operation(summary = "按文件编号查询上传文件详情")
    public RestResult<UploadFileDetailVO> get(@PathVariable Long id) {
        return RestResult.ofData(uploadFileService.get(id));
    }
}
