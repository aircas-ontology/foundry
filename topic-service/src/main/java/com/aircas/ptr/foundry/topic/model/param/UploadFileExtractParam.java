package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "抽取上传文件。页面只传文件编号，文本和实例取上传文件记录")
public class UploadFileExtractParam {

    @Schema(description = "文件编号", example = "1")
    @NotNull(message = "文件编号不能为空")
    private Long fileId;
}
