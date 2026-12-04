package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "更新上传文件抽取进度")
public class UploadFileExtractProgressParam {

    @Schema(description = "文件编号", example = "1")
    @NotNull(message = "文件编号不能为空")
    private Long id;

    @Schema(description = "抽取进度：0未抽取，1抽取中，2抽取完成，3抽取失败", example = "1")
    @NotNull(message = "抽取进度不能为空")
    @Min(value = 0, message = "抽取进度只能为0、1、2、3")
    @Max(value = 3, message = "抽取进度只能为0、1、2、3")
    private Integer extractProgress;
}
