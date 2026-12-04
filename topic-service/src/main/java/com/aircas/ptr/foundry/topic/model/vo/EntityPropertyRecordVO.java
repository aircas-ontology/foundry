package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "实体属性记录")
public class EntityPropertyRecordVO {

    @Schema(description = "编号")
    private Long id;

    @Schema(description = "文件编号")
    private Long fileId;

    @Schema(description = "实例主键")
    private String entityPrimaryKey;

    @Schema(description = "对象编号")
    private String ontologyUniqueIdentifier;

    @Schema(description = "属性接口名称")
    private String propertyApiName;

    @Schema(description = "属性显示名称")
    private String propertyDisplayName;

    @Schema(description = "属性唯一标识")
    private String propertyUniqIdentifier;

    @Schema(description = "属性值，JSON文本，如[8]")
    private String propertyValues;
}
