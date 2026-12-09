package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "已保存关联关系分类统计")
public class SavedRelationCategoryVO {

    @Schema(description = "字典编号")
    private Long id;

    @Schema(description = "类型，字典编号")
    private String type;

    @Schema(description = "名称，字典名称")
    private String name;

    @Schema(description = "已保存关联关系数量")
    private Long quantity;
}
