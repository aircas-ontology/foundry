package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.GlobalSearchParam;
import com.aircas.ptr.foundry.ontology.model.param.VectorSearchParam;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;
import com.aircas.ptr.foundry.ontology.service.GlobalSearchService;
import com.aircas.ptr.foundry.ontology.service.VectorSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "全局检索接口")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
@Validated
public class GlobalSearchController {

    private final GlobalSearchService globalSearchService;
    private final VectorSearchService vectorSearchService;

    /**
     * 全局检索：输入查询内容，默认同时检索五个对象索引
     * （ontology_space / ontology_meta / ontology_property / ontology_instance / ontology_link_group），
     * 传 searchType（1=空间 2=对象 3=关系 4=属性 5=实例）只检索对应索引，
     * 匹配文档所有字段，按相关性得分降序返回命中项（名称/类型/描述/空间 id/对象 id/实例 id/属性 id）。
     */
    @PostMapping("/global")
    @Operation(summary = "全局检索（默认跨五个对象索引，可用 searchType 只查空间/对象/关系/属性/实例，按相关性排序返回名称/类型/描述及各业务 id）")
    public RestResult<List<GlobalSearchHitVO>> globalSearch(@RequestBody @Validated GlobalSearchParam param) {
        return RestResult.ofData(globalSearchService.search(param));
    }

    /**
     * 向量全局检索：查询词先算成向量，再按余弦相似度取最近邻，检索源是 Milvus。
     * 与 /search/global 同口径（可见范围规则一致、返回体一致，多带一个 score），
     * 差别只在：这里能容错漏字/音译变体的长专名，词面与前缀匹配仍然只归 ES。
     * searchType 比 ES 多一个取值 6=行为（ES 没有行为索引）。
     */
    @PostMapping("/global/vector")
    @Operation(summary = "向量全局检索（Milvus 语义召回，六类：空间/对象/关系/属性/实例/行为，按余弦相似度排序并返回 score）")
    public RestResult<List<GlobalSearchHitVO>> vectorSearch(@RequestBody @Validated VectorSearchParam param) {
        return RestResult.ofData(vectorSearchService.search(param));
    }
}
