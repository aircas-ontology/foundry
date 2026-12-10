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
@Schema(description = "确认并更新实体属性")
public class EntityUpdatePropertyParam {

    @Schema(description = "数据主键", example = "1")
    @NotBlank(message = "数据主键不能为空")
    private String dataPrimaryKey;

    @Schema(description = "实体主键", example = "1")
    @NotBlank(message = "实体主键不能为空")
    private String entityPrimaryKey;

    @Schema(description = "属性存储分组", example = "main")
    @NotBlank(message = "属性存储分组不能为空")
    private String storageGroup;

    @Schema(description = "对象编号", example = "abcdef")
    @NotBlank(message = "对象编号不能为空")
    private String ontologyIdentifier;

    @Schema(description = "属性列表")
    @NotEmpty(message = "属性列表不能为空")
    @Valid
    private List<Prop> props;

    @Data
    @Schema(description = "属性")
    public static class Prop {

        @Schema(description = "属性接口名称", example = "name")
        @NotBlank(message = "属性接口名称不能为空")
        private String propertyApiName;

        @Schema(description = "属性值", example = "1")
        @NotNull(message = "属性值不能为空")
        @JsonProperty("propertyValues")
        @JsonAlias("propertyValue")
        private Object propertyValues;
    }
}
