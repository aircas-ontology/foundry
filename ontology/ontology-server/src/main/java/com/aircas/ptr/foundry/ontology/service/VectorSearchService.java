package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.VectorSearchParam;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;

import java.util.List;

/**
 * 向量全局检索：与 {@link GlobalSearchService} 同口径，检索源换成 Milvus。
 * <p>
 * 词面/前缀检索仍然只归 ES，这里只补语义召回，返回体复用 GlobalSearchHitVO（多带一个 score）。
 */
public interface VectorSearchService {

    List<GlobalSearchHitVO> search(VectorSearchParam param);
}
