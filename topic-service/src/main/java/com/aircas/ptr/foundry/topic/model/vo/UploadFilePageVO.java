package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "上传文件分页")
public class UploadFilePageVO {

    @Schema(description = "文件编号")
    private Long id;

    @Schema(description = "文件名称")
    private String fileName;

    @Schema(description = "文件类型")
    private String fileType;

    @Schema(description = "文件URL地址")
    private String fileUrl;

    @Schema(description = "实例主键")
    private String entityPrimaryKey;

    @Schema(description = "对象编号")
    private String ontologyUniqueIdentifier;

    @Schema(description = "抽取进度：0未抽取，1抽取中，2抽取完成，3抽取失败")
    private Integer extractProgress;

    @Schema(description = "上传人员")
    private String uploader;

    @Schema(description = "创建时间，即文件上传时间")
    private Date createTime;

    @Schema(description = "抽取时间")
    private Date extractTime;
}
