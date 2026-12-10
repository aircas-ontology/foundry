package com.aircas.ptr.foundry.topic.model.param;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "确认并更新实体属性。属性列表与上传文件详情中的实例属性一致，可修改后一次提交")
public class EntityUpdatePropertyParam {

    @Schema(description = "文件编号", example = "1")
    @NotNull(message = "文件编号不能为空")
    private Long fileId;

    @Schema(description = "实例属性列表")
    @NotEmpty(message = "属性列表不能为空")
    @Valid
    private List<Property> properties;

    @Data
    @Schema(description = "实例属性")
    public static class Property {

        @Schema(description = "实体属性记录编号。与上传文件详情里的记录编号一致；详情若返回的是历史编号，则按文件和属性自动匹配记录")
        private Long recordId;

        @Schema(description = "编号。未单独传记录编号时，会先按这个编号查找实体属性记录")
        private Long id;

        @Schema(description = "数据主键", example = "3")
        @NotBlank(message = "数据主键不能为空")
        private String dataPrimaryKey;

        @Schema(description = "实体主键", example = "3")
        @NotBlank(message = "实体主键不能为空")
        private String entityPrimaryKey;

        @Schema(description = "属性存储分组", example = "main")
        @NotBlank(message = "属性存储分组不能为空")
        private String storageGroup;

        @Schema(description = "对象编号", example = "f357a3811a8648d681adb87352d06285")
        @NotBlank(message = "对象编号不能为空")
        @JsonProperty("ontologyIdentifier")
        @JsonAlias("ontologyUniqueIdentifier")
        private String ontologyIdentifier;

        @Schema(description = "属性接口名称", example = "imaging_resolution")
        @NotBlank(message = "属性接口名称不能为空")
        private String propertyApiName;

        @Schema(description = "属性显示名称", example = "成像分辨率")
        private String propertyDisplayName;

        @Schema(description = "属性唯一标识")
        private String propertyUniqIdentifier;

        @Schema(description = "属性值", example = "12")
        @NotNull(message = "属性值不能为空")
        @JsonProperty("propertyValue")
        @JsonAlias("propertyValues")
        private Object propertyValue;

        @Schema(description = "属性分类编号", example = "78")
        private Long categoryId;

        @Schema(description = "属性元数据，JSON文本")
        private String metadata;

        @Schema(description = "是否修改：1已修改", example = "1")
        private Integer modified;

        @Schema(description = "开始位置", example = "0")
        private Integer start;

        @Schema(description = "结束位置", example = "8")
        private Integer end;
    }
}
