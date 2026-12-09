package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.dto.cdc.OntologyActionCdcDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyInstanceDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyLinkGroupDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyMetaDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyPropertyDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologySpaceDTO;

import java.util.List;
import java.util.Set;

/**
 * Milvus 检索投影写侧：与 ES 双写，只写向量不做查询。
 * <p>
 * 两条契约别混用：
 * <ul>
 *   <li>{@code sync*} / {@code delete*}——CDC 链路用的异步单条投递，不阻塞调用线程也不抛异常。
 *       embedding 是外部 HTTP 调用，不能把它压进 Kafka 消费线程（会顶过 max.poll.interval 把消费者踢出组）；
 *       写失败或队列满丢弃只记日志。</li>
 *   <li>{@code reindex*}——全量重灌用的同步批量写，在调用线程上跑，返回本次计数。
 *       只在 HTTP 全量同步接口里调用，不要放进 CDC。</li>
 * </ul>
 */
public interface VectorSyncService {

    void syncSpace(EsOntologySpaceDTO dto);

    void syncMeta(EsOntologyMetaDTO dto);

    void syncProperty(EsOntologyPropertyDTO dto);

    void syncLinkGroup(EsOntologyLinkGroupDTO dto);

    void syncInstance(EsOntologyInstanceDTO dto);

    void syncAction(OntologyActionCdcDTO dto);

    void deleteSpace(long id);

    void deleteMeta(long id);

    void deleteProperty(long id);

    void deleteLinkGroup(long id);

    void deleteAction(long id);

    void deleteInstance(String pk);

    /** 对象删除后级联清理该对象下的实例向量 */
    void deleteInstancesOfOntology(String ontologyUid);

    /** 空间删除后级联清理该空间下的实例向量 */
    void deleteInstancesOfSpace(long spaceId);

    /** Milvus 已启用且 embedding 已配置——全量重灌据此整段跳过，不做无谓的读库 */
    boolean isReady();

    /** 未就绪的具体原因（配置项名），已就绪返回 null；调用方用它把原因带回结果里 */
    String notReadyReason();

    /**
     * 一次全量重灌某一类的计数（本次执行量，不是累计）。
     *
     * @param synced       成功写入条数
     * @param deleted      作为孤儿清理掉的条数
     * @param failed       本类写入失败条数（&gt;0 即投影有缺口，需重跑补齐）
     * @param sweepSkipped 集合内存量达到扫描上限，本次跳过孤儿清理
     */
    record ReindexCount(long synced, long deleted, long failed, boolean sweepSkipped) {

        public static final ReindexCount ZERO = new ReindexCount(0, 0, 0, false);
    }

    /**
     * 空间向量全量重灌：批量 embed + 批量 upsert，随后把集合内 pk 不在 {@code docs} 里的行当孤儿删除。
     * <p>
     * 入参被当成该类的全集，传子集会删掉子集以外的全部投影——全量同步必须整体调用。
     * 与 {@link #syncSpace(EsOntologySpaceDTO)} 的异步单条投递不同，这里是同步执行并返回计数，
     * 只给全量重灌用（CDC 链路仍然走异步，避免把外部 embedding 调用压进消费线程）。
     * 单批 embed 失败只计入 {@code failed} 并继续下一批，不抛异常。
     */
    ReindexCount reindexSpace(List<EsOntologySpaceDTO> docs);

    /** 对象向量全量重灌，全集语义同 {@link #reindexSpace(List)} */
    ReindexCount reindexMeta(List<EsOntologyMetaDTO> docs);

    /** 属性向量全量重灌，全集语义同 {@link #reindexSpace(List)} */
    ReindexCount reindexProperty(List<EsOntologyPropertyDTO> docs);

    /** 关系分组向量全量重灌，全集语义同 {@link #reindexSpace(List)} */
    ReindexCount reindexLinkGroup(List<EsOntologyLinkGroupDTO> docs);

    /** 行为向量全量重灌，全集语义同 {@link #reindexSpace(List)}；ES 侧没有行为索引，这一段只影响向量库 */
    ReindexCount reindexAction(List<OntologyActionCdcDTO> docs);

    /**
     * 实例向量批量写入：调用方按页喂，不做孤儿清理（实例集合量级大，全集扫描不划算），
     * 收尾用 {@link #sweepInstanceOrphans(String, Set)} 按对象维度清。
     */
    ReindexCount reindexInstances(List<EsOntologyInstanceDTO> docs);

    /** 实例向量孤儿清理：删除该对象下 pk 不在 {@code expectedPks} 里的行 */
    ReindexCount sweepInstanceOrphans(String ontologyUid, Set<String> expectedPks);
}
