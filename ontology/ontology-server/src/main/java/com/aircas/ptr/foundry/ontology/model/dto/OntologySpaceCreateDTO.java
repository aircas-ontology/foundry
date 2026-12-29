package com.aircas.ptr.foundry.ontology.model.dto;

import com.aircas.ptr.foundry.ontology.model.param.ActionCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryCreateParam;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Accessors(chain = true)
public class OntologySpaceCreateDTO {

    private OntologySpaceDTO ontologySpace;

    private OntologyCategoryCreateParam ontologyCategory;

    /**
     * 空间下的对象（含属性、关系定义、实例数据）
     */
    private List<OntologyCreateDTO> ontologies;

    /**
     * 关系分类树（顶层为根节点"全部"），对象关系据此还原所属分类
     */
    private OntologyLinkCategoryCreateParam linkCategory;

    /**
     * 空间下的对象关系（ontology_link_group）
     */
    private List<OntologyLinkDTO> links;

    /**
     * 空间级函数（排除容器算子，每个 api 只带最新版本）
     */
    private List<OntologyFunctionDTO> functions;

    /**
     * 行为分类树（顶层为根节点"全部"），行为据此还原所属分类
     */
    private ActionCategoryCreateParam actionCategory;

    /**
     * 空间下的行为与行为树（绑定容器算子的行为不导出），普通行为在前、行为树在后
     */
    private List<OntologyActionExportDTO> actions;

    /**
     * 空间下的行为调度（定时调度与规则调度），只导出绑定的行为已随空间导出的调度；导入后默认停用
     */
    private List<OntologySchedulingExportDTO> schedulings;

}
