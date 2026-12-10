package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "上传文件分页查询。关键词可以不传，不传时查询全部未删除数据")
public class UploadFilePageQueryParam {

    @Schema(description = "关键词，模糊匹配文件名称、编号、关联本体空间名称")
    @Size(max = 256, message = "关键词最长256个字符")
    private String keyword;

    @Schema(description = "对象编号，精确匹配；与实例主键一起传时按对象下的实例过滤", example = "ea512d439cd34c6ebbcde6b692261ab5")
    @Size(max = 255, message = "对象编号最长255个字符")
    private String ontologyUniqueIdentifier;

    @Schema(description = "实例主键，精确匹配；不同对象下实例主键可能相同，建议同时传对象编号", example = "3")
    @Size(max = 128, message = "实例主键最长128个字符")
    private String entityPrimaryKey;

    @Schema(description = "页码，从1开始", example = "1")
    @Min(value = 1, message = "pageNum最小为1")
    private Integer pageNum = 1;

    @Schema(description = "每页条数", example = "10")
    @Min(value = 1, message = "pageSize最小为1")
    @Max(value = 200, message = "pageSize最大为200")
    private Integer pageSize = 10;
}
