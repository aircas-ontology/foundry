package com.aircas.ptr.foundry.topic.model.param;

import com.aircas.ptr.foundry.common.constant.DateFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
@Schema(description = "创建上传文件。文件本身用表单字段 file 上传，只支持单个文件")
public class UploadFileCreateParam {

    @Schema(description = "关联本体空间编号，多个用逗号分割", example = "156,157")
    @Size(max = 1024, message = "关联本体空间编号最长1024个字符")
    private String ontologySpace;

    @Schema(description = "关联本体空间名称", example = "海上空间")
    @Size(max = 1024, message = "关联本体空间名称最长1024个字符")
    private String ontologySpaceName;

    @Schema(description = "文件URL地址", example = "http://127.0.0.1:9000/files/report.pdf")
    @Size(max = 1024, message = "文件URL地址最长1024个字符")
    private String fileUrl;

    @Schema(description = "实例主键", example = "3")
    @NotBlank(message = "实例主键不能为空")
    @Size(max = 128, message = "实例主键最长128个字符")
    private String entityPrimaryKey;

    @Schema(description = "对象编号", example = "ea512d439cd34c6ebbcde6b692261ab5")
    @NotBlank(message = "对象编号不能为空")
    @Size(max = 255, message = "对象编号最长255个字符")
    private String ontologyUniqueIdentifier;

    @Schema(description = "抽取进度，不传默认为0", example = "0")
    @Min(value = 0, message = "抽取进度不能小于0")
    private Integer extractProgress;

    @Schema(description = "上传人员，由页面传入，不传时默认为admin", example = "admin")
    @Size(max = 64, message = "上传人员最长64个字符")
    private String uploader;

    @Schema(description = "抽取时间", example = "2026-11-09 00:00:00")
    @DateTimeFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT)
    private Date extractTime;
}
