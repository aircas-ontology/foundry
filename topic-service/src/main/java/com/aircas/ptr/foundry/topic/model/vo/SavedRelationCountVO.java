package com.aircas.ptr.foundry.topic.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "已保存关联关系统计")
public class SavedRelationCountVO {

    @Schema(description = "已保存关联关系总数")
    private Long total;

    @Schema(description = "按隐含关系类型字典分类的数量")
    private List<SavedRelationCategoryVO> categories;
}
