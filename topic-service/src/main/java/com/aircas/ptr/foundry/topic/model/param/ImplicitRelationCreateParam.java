package com.aircas.ptr.foundry.topic.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建隐含关系")
public class ImplicitRelationCreateParam {

    @Schema(description = "所属空间", example = "space-a")
    @NotBlank(message = "所属空间不能为空")
    @Size(max = 128, message = "所属空间最长128个字符")
    private String belongSpace;

    @Schema(description = "关系跳数，由页面传入", example = "2")
    @NotNull(message = "关系跳数不能为空")
    @Min(value = 0, message = "关系跳数不能小于0")
    private Integer hopCount;

    @Schema(description = "关联类型，由页面传入", example = "隶属")
    @NotBlank(message = "关联类型不能为空")
    @Size(max = 64, message = "关联类型最长64个字符")
    private String relationType;

    @Schema(description = "实体开始id", example = "4")
    @NotBlank(message = "实体开始id不能为空")
    @Size(max = 128, message = "实体开始id最长128个字符")
    private String entityPrimaryKeyFrom;

    @Schema(description = "对象开始id", example = "ea512d439cd34c6ebbcde6b692261ab5")
    @NotBlank(message = "对象开始id不能为空")
    @Size(max = 255, message = "对象开始id最长255个字符")
    private String ontologyFrom;

    @Schema(description = "开始实体名称", example = "qxh-test")
    @NotBlank(message = "开始实体名称不能为空")
    @Size(max = 256, message = "开始实体名称最长256个字符")
    private String displayNameFrom;
}
