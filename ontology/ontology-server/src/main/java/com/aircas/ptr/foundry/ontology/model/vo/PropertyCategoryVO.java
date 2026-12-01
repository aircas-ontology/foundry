package com.aircas.ptr.foundry.ontology.model.vo;


import io.swagger.v3.oas.annotations.media.Schema;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyPropertyInfoVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "对象属性分类VO")
public class PropertyCategoryVO {

    @Schema(name = "categoryId", description = "分类id", example = "1")
    private Integer categoryId;

    @Schema(name = "name", description = "分类名称", example = "平台")
    private String name;

    @Schema(name = "propertyInfos", description = "该分类下的属性列表")
    private List<OntologyPropertyInfoVO> propertyInfos;

    @Schema(name = "children", description = "子分类")
    private List<PropertyCategoryVO> children;

    @Schema(name = "metadataSchema", description = "对象的属性元数据 schema 树，只在根节点返回")
    private PropertyMetadataSchemaVO metadataSchema;

}
