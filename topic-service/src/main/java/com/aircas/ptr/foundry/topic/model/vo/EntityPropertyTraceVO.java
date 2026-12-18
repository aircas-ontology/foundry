package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
@Schema(description = "实体属性回溯。抽取记录为旧值，最近一次确认历史为新值")
public class EntityPropertyTraceVO {

    @Schema(description = "实体属性记录编号")
    private Long id;

    @Schema(description = "实体属性历史编号")
    private Long historyId;

    @Schema(description = "文件编号")
    private Long fileId;

    @Schema(description = "实例主键")
    private String entityPrimaryKey;

    @Schema(description = "对象编号")
    private String ontologyUniqueIdentifier;

    @Schema(description = "数据主键")
    private String dataPrimaryKey;

    @Schema(description = "属性存储分组")
    private String storageGroup;

    @Schema(description = "属性接口名称")
    private String propertyApiName;

    @Schema(description = "属性显示名称")
    private String propertyDisplayName;

    @Schema(description = "属性唯一标识")
    private String propertyUniqIdentifier;

    @Schema(description = "旧值，来自实体属性记录")
    private String propertyValue;

    @Schema(description = "新值，来自实体属性历史")
    private String newPropertyValue;

    @Schema(description = "属性分类编号")
    private Long categoryId;

    @Schema(description = "属性元数据，JSON文本")
    private String metadata;

    @Schema(description = "是否修改：1已修改")
    private Integer modified;

    @Schema(description = "开始位置")
    private Integer start;

    @Schema(description = "结束位置")
    private Integer end;

    @Schema(description = "创建时间，来自实体属性记录")
    private Date createTime;

    @Schema(description = "更新时间，来自实体属性历史的创建时间")
    private Date updateTime;

    @Schema(description = "来源文本，来自文件内容")
    private String sourceText;
}
