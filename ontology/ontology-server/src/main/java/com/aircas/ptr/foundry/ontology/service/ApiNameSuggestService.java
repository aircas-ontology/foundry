package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.ApiNameSuggestParam;
import com.aircas.ptr.foundry.ontology.model.vo.ApiNameSuggestVO;

public interface ApiNameSuggestService {

    /**
     * 根据中文 displayName 生成英文 apiName 建议，并按 kind 的作用域查重加后缀。
     * 结果只是编辑参考，保存时仍走各业务原有的 apiName 校验。
     */
    ApiNameSuggestVO suggest(ApiNameSuggestParam param);
}
