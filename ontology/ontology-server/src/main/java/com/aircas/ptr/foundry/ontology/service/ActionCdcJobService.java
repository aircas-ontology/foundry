package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.dto.cdc.OntologyActionCdcDTO;

/**
 * 主库 ontology_action 的 CDC 处理。
 * <p>
 * 行为既没有 ES 索引也没有图库文档，本次只为向量检索投影（Milvus）服务；
 * 后续若给行为补 ES 索引，在实现里与向量同步并列挂钩即可。
 */
public interface ActionCdcJobService {

    void handleCreateCdc(OntologyActionCdcDTO after);

    boolean handleUpdateCdc(OntologyActionCdcDTO before, OntologyActionCdcDTO after);

    boolean handleDeleteCdc(OntologyActionCdcDTO before);
}
