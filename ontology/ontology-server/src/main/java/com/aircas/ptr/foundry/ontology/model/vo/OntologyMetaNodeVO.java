package com.aircas.ptr.foundry.ontology.model.vo;


import com.aircas.ptr.foundry.ontology.model.enums.OntologySourceEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Accessors(chain = true)
@Schema(description = "对象节点信息")
public class OntologyMetaNodeVO {

    /**
     * 唯一标识
     */
    @Schema(name = "uniqueIdentifier")
    private String uniqueIdentifier;

    /**
     * 对象名称
     */
    @Schema(name = "displayName", description = "对象名称", example = "飞机")
    private String displayName;


    @Schema(name = "parentUniqueIdentifier")
    private String parentUniqueIdentifier;

    @Schema(name = "source", description = "对象创建来源：MANUAL 手动创建 / ASSET_BUILD 资产构建 / DATASOURCE_BUILD 数据源构建 / LLM_BUILD 大模型构建 / IMPORT 导入创建 / TOPIC_COPY 主题创建 / CANVAS 画布构建；存量对象为空")
    private OntologySourceEnum source;

    @Schema(name = "sourceName", description = "对象创建来源名称")
    private String sourceName;

    /**
     * 子对象
     */
    @Schema(name = "childNodes")
    private List<OntologyMetaNodeVO> childNodes;

}
