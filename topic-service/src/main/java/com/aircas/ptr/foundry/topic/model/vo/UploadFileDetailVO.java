package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "上传文件详情")
public class UploadFileDetailVO {

    @Schema(description = "文件编号")
    private Long id;

    @Schema(description = "文件名称")
    private String fileName;

    @Schema(description = "文件URL地址")
    private String fileUrl;

    @Schema(description = "实例主键")
    private String entityPrimaryKey;

    @Schema(description = "对象编号")
    private String ontologyUniqueIdentifier;

    @Schema(description = "是否删除：0未删除，1已删除")
    private Integer deleted;

    @Schema(description = "是否修改：属性列表中有一条为1则为1，否则为0")
    private Integer modified;

    @Schema(description = "实例属性列表")
    private List<EntityPropertyRecordVO> instancePropertyList;
}
