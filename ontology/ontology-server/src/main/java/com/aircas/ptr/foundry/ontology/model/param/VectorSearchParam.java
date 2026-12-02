package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "向量全局检索参数（与 /search/global 同口径，检索源换成 Milvus）")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VectorSearchParam {

    @Schema(name = "keyword", description = "查询内容，先算成向量再按余弦相似度取最近邻", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "查询内容不能为空")
    private String keyword;

    @Schema(name = "searchType",
            description = "检索类型：1=空间（含主题） 2=对象 3=关系 4=属性 5=实例 6=行为；不传则六类全查，各自取 top size 后按相似度合并排序")
    @Min(value = 1, message = "检索类型取值范围为 1-6（1=空间 2=对象 3=关系 4=属性 5=实例 6=行为）")
    @Max(value = 6, message = "检索类型取值范围为 1-6（1=空间 2=对象 3=关系 4=属性 5=实例 6=行为）")
    private Integer searchType;

    @Schema(name = "size", description = "每类返回条数上限，缺省 100")
    private Integer size;

    @Schema(name = "minScore",
            description = "余弦相似度下限（0~1），缺省不过滤。在返回结果上过滤，不依赖服务端 radius 语义")
    @Min(value = 0, message = "minScore 取值范围为 0-1")
    @Max(value = 1, message = "minScore 取值范围为 0-1")
    private Float minScore;
}
