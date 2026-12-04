package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "抽取上传文件")
public class UploadFileExtractParam {

    @Schema(description = "文件编号", example = "1")
    @NotNull(message = "文件编号不能为空")
    private Long fileId;

    @Schema(description = "抽取文本", example = "3号对象单价调整为8，最近出动时间改为2026-10-01T08:00:00.000Z")
    @NotBlank(message = "抽取文本不能为空")
    private String text;

    @Schema(description = "抽取实例")
    @Valid
    @NotEmpty(message = "抽取实例不能为空")
    private List<Instance> instances;

    @Data
    @Schema(description = "抽取实例")
    public static class Instance {

        @Schema(description = "实例主键", example = "3")
        @NotNull(message = "实例主键不能为空")
        private Object entityPrimaryKey;

        @Schema(description = "对象编号", example = "ea512d439cd34c6ebbcde6b692261ab5")
        @NotBlank(message = "对象编号不能为空")
        @Size(max = 255, message = "对象编号最长255个字符")
        private String ontologyUniqueIdentifier;
    }
}
