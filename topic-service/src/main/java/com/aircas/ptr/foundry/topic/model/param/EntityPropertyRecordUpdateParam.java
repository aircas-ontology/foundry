package com.aircas.ptr.foundry.topic.model.param;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新实体属性记录")
public class EntityPropertyRecordUpdateParam {

    @Schema(description = "编号", example = "1")
    @NotNull(message = "编号不能为空")
    private Long id;

    @Schema(description = "文件编号", example = "1")
    @NotNull(message = "文件编号不能为空")
    private Long fileId;

    @Schema(description = "实例主键", example = "3")
    @NotNull(message = "实例主键不能为空")
    private JsonNode entityPrimaryKey;

    @Schema(description = "对象编号", example = "ea512d439cd34c6ebbcde6b692261ab5")
    @NotBlank(message = "对象编号不能为空")
    @Size(max = 255, message = "对象编号最长255个字符")
    private String ontologyUniqueIdentifier;

    @Schema(description = "数据主键", example = "1001")
    @Size(max = 128, message = "数据主键最长128个字符")
    private String dataPrimaryKey;

    @Schema(description = "属性存储分组", example = "main")
    @Size(max = 128, message = "属性存储分组最长128个字符")
    private String storageGroup;

    @Schema(description = "属性接口名称", example = "unit_cost")
    @NotBlank(message = "属性接口名称不能为空")
    @Size(max = 128, message = "属性接口名称最长128个字符")
    private String propertyApiName;

    @Schema(description = "属性显示名称", example = "单价")
    @NotBlank(message = "属性显示名称不能为空")
    @Size(max = 256, message = "属性显示名称最长256个字符")
    private String propertyDisplayName;

    @Schema(description = "属性唯一标识", example = "61c7f8a6ecbc461cba25bf8cf88ecdb5")
    @NotBlank(message = "属性唯一标识不能为空")
    @Size(max = 255, message = "属性唯一标识最长255个字符")
    private String propertyUniqIdentifier;

    @Schema(description = "属性值", example = "8")
    @NotNull(message = "属性值不能为空")
    private JsonNode propertyValue;

    @Schema(description = "属性分类编号", example = "2187")
    private Long categoryId;

    @Schema(description = "属性元数据，JSON文本", example = "{\"unit\":\"\"}")
    private String metadata;

    @Schema(description = "是否修改：1已修改", example = "1")
    private Integer modified;

    @Schema(description = "开始位置", example = "0")
    private Integer start;

    @Schema(description = "结束位置", example = "8")
    private Integer end;
}
