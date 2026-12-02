package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.dto.cdc.OntologyActionCdcDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyInstanceDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyLinkGroupDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyMetaDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyPropertyDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologySpaceDTO;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.milvus.EmbeddingClient;
import com.aircas.ptr.foundry.ontology.repository.milvus.MilvusVectorClient;
import com.aircas.ptr.foundry.ontology.service.VectorSyncService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.gson.JsonObject;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Milvus 检索投影写侧实现。
 * <p>
 * 只做向量，不做全文：词面检索留在 ES。因此每个集合仅一路 FLOAT_VECTOR，
 * 也就绕开了 Milvus “analyzer 建后不可改、只能重建集合” 的约束。
 * <p>
 * 实例的 embed_text 只取实例名本身，不拼对象名/空间名——这不是省事：
 * 拼了之后对象或空间改名就必须重算该对象下全部实例向量（改名回刷链路会从 ES 一路扩到向量重算），
 * 名称检索的收益抵不上这个代价。要改就在 {@link #buildInstanceText} 一处改。
 */
@Slf4j
@Service
public class VectorSyncServiceImpl implements VectorSyncService {

    /** 实例文档本身没有状态位，能写进来就是有效行 */
    private static final int STATUS_VALID = 1;
    /** 一次拼进 embed_text 的对象名上限，防止行为挂了大量对象时文本失控 */
    private static final int MAX_PARENT_NAMES = 20;
    /** 待写向量的排队上限：够吸收一次快照重放突发，满了直接丢，绝不反压 CDC 消费线程 */
    private static final int QUEUE_CAPACITY = 5000;
    /**
     * Milvus 的 query 没有 match_all，用分区键兜一个恒真条件：
     * 每条写入都带 space_id（取不到落 0），所以 space_id >= 0 等价于全量。
     */
    private static final String MATCH_ALL_FILTER = "space_id >= 0";
    /** 孤儿扫描一次拉多少 pk，与 ES 侧 MAX_SCAN_SIZE 同口径；达到上限就不敢删，只告警 */
    private static final int SCAN_LIMIT = 10000;
    /** 一次批量删除的 pk 条数 */
    private static final int DELETE_CHUNK = 500;

    /** 待写的一行：行体 + 参与向量化的文本 + 日志标识 */
    private record VectorRow(JsonObject row, String text, String label) {
    }

    private final AtomicBoolean noEmbeddingConfigured = new AtomicBoolean(false);
    private final AtomicLong droppedCount = new AtomicLong();
    private final ExecutorService vectorExecutor = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(QUEUE_CAPACITY),
            r -> {
                Thread thread = new Thread(r, "vector-sync");
                thread.setDaemon(true);
                return thread;
            });

    @Autowired
    MilvusVectorClient milvus;
    @Autowired
    EmbeddingClient embedding;
    @Autowired
    OntologyMetaMapper metaMapper;
    @Autowired
    OntologySpaceMapper spaceMapper;

    @Value("${foundry.integration.milvus.collection.space:ontology_space_vec}")
    String spaceCollection;
    @Value("${foundry.integration.milvus.collection.meta:ontology_meta_vec}")
    String metaCollection;
    @Value("${foundry.integration.milvus.collection.property:ontology_property_vec}")
    String propertyCollection;
    @Value("${foundry.integration.milvus.collection.link:ontology_link_vec}")
    String linkCollection;
    @Value("${foundry.integration.milvus.collection.action:ontology_action_vec}")
    String actionCollection;
    @Value("${foundry.integration.milvus.collection.instance:ontology_instance_vec}")
    String instanceCollection;
    /** 全量重灌一次提交给 embedding 的条数，按服务端批量上限调 */
    @Value("${foundry.integration.embedding.batch-size:64}")
    int embedBatchSize;

    @Override
    public void syncSpace(EsOntologySpaceDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(spaceCollection, spaceRow(dto));
    }

    @Override
    public void syncMeta(EsOntologyMetaDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(metaCollection, metaRow(dto));
    }

    @Override
    public void syncProperty(EsOntologyPropertyDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(propertyCollection, propertyRow(dto));
    }

    @Override
    public void syncLinkGroup(EsOntologyLinkGroupDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(linkCollection, linkGroupRow(dto));
    }

    @Override
    public void syncInstance(EsOntologyInstanceDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(instanceCollection, instanceRow(dto));
    }

    @Override
    public void syncAction(OntologyActionCdcDTO dto) {
        if (!milvus.isEnabled()) {
            return;
        }
        write(actionCollection, actionRow(dto));
    }

    private VectorRow spaceRow(EsOntologySpaceDTO dto) {
        if (dto == null || dto.getId() == null) {
            return null;
        }
        String text = buildText(dto.getDisplayName(), dto.getApiName(), dto.getDescription());
        // 空间文档的 space_id 就是它自己的 id，与 ES 侧“空间索引按 _id 过滤”保持一致；
        // ES 的空间 DTO 没有 status 字段（空间索引不按状态过滤），向量侧同样落有效
        JsonObject row = baseRow(dto.getId(), dto.getId(), STATUS_VALID,
                dto.getDisplayName(), dto.getApiName(), text);
        row.addProperty("username", str(dto.getUsername()));
        row.addProperty("space_type", num(dto.getType()));
        row.addProperty("description", cut(dto.getDescription(), 2048));
        return new VectorRow(row, text, "空间[" + dto.getId() + "]");
    }

    private VectorRow metaRow(EsOntologyMetaDTO dto) {
        if (dto == null || dto.getId() == null) {
            return null;
        }
        String text = buildText(dto.getDisplayName(), dto.getApiName(), dto.getDescription(), dto.getSpaceName());
        JsonObject row = baseRow(dto.getId(), num(dto.getOntologySpaceId()), dto.getStatus(),
                dto.getDisplayName(), dto.getApiName(), text);
        row.addProperty("uid", str(dto.getUniqueIdentifier()));
        row.addProperty("space_name", cut(dto.getSpaceName(), 512));
        row.addProperty("space_type", num(dto.getSpaceType()));
        row.addProperty("description", cut(dto.getDescription(), 2048));
        return new VectorRow(row, text, "对象[" + dto.getUniqueIdentifier() + "]");
    }

    private VectorRow propertyRow(EsOntologyPropertyDTO dto) {
        if (dto == null || dto.getId() == null) {
            return null;
        }
        // 只按名称/apiName 召回；description 与所属对象名仍作标量列写入，检索回显不受影响
        String text = buildText(dto.getDisplayName(), dto.getApiName());
        JsonObject row = baseRow(dto.getId(), num(dto.getOntologySpaceId()), dto.getStatus(),
                dto.getDisplayName(), dto.getApiName(), text);
        row.addProperty("uid", str(dto.getUniqueIdentifier()));
        row.addProperty("ontology_uid", str(dto.getOntologyUniqueIdentifier()));
        row.addProperty("ontology_name", cut(dto.getOntologyName(), 512));
        row.addProperty("space_name", cut(dto.getSpaceName(), 512));
        row.addProperty("space_type", num(dto.getSpaceType()));
        row.addProperty("property_type", str(dto.getPropertyType()));
        row.addProperty("description", cut(dto.getDescription(), 2048));
        return new VectorRow(row, text, "属性[" + dto.getUniqueIdentifier() + "]");
    }

    private VectorRow linkGroupRow(EsOntologyLinkGroupDTO dto) {
        if (dto == null || dto.getId() == null) {
            return null;
        }
        // Milvus 没有 join，关系两端的名字必须冗余进来
        List<String> endNames = resolveOntologyNames(Arrays.asList(
                dto.getOntologyUniqueIdentifierFrom(), dto.getOntologyUniqueIdentifierTo()));
        String text = buildText(dto.getName(), dto.getType(), endNames.get(0), endNames.get(1), dto.getSpaceName());
        JsonObject row = baseRow(dto.getId(), num(dto.getOntologySpaceId()), dto.getStatus(),
                dto.getName(), str(dto.getType()), text);
        row.addProperty("uid", str(dto.getUniqueIdentifier()));
        row.addProperty("from_uid", str(dto.getOntologyUniqueIdentifierFrom()));
        row.addProperty("to_uid", str(dto.getOntologyUniqueIdentifierTo()));
        row.addProperty("from_name", cut(endNames.get(0), 512));
        row.addProperty("to_name", cut(endNames.get(1), 512));
        row.addProperty("link_type", str(dto.getType()));
        row.addProperty("space_name", cut(dto.getSpaceName(), 512));
        row.addProperty("space_type", num(dto.getSpaceType()));
        return new VectorRow(row, text, "关系[" + dto.getUniqueIdentifier() + "]");
    }

    private VectorRow instanceRow(EsOntologyInstanceDTO dto) {
        if (dto == null || StringUtils.isBlank(dto.getPk())) {
            return null;
        }
        String text = buildInstanceText(dto.getName());
        JsonObject row = baseRow(cut(dto.getPk(), 768), num(dto.getSpaceId()), STATUS_VALID,
                dto.getName(), dto.getApiName(), text);
        row.addProperty("ontology_uid", str(dto.getOntologyUid()));
        row.addProperty("ontology_name", cut(dto.getOntologyName(), 512));
        row.addProperty("space_name", cut(dto.getSpaceDisplayName(), 512));
        row.addProperty("space_type", num(dto.getSpaceType()));
        row.addProperty("schema_name", cut(dto.getSchema(), 256));
        row.addProperty("table_name", cut(dto.getTableName(), 256));
        row.addProperty("pk_value", cut(pkValueOf(dto.getPk()), 256));
        return new VectorRow(row, text, "实例[" + dto.getPk() + "]");
    }

    private VectorRow actionRow(OntologyActionCdcDTO dto) {
        if (dto == null || dto.getId() == null) {
            return null;
        }
        List<String> uids = splitUids(dto.getOntologyUniqueIdentifier());
        List<String> names = resolveOntologyNames(uids);
        String objectNames = names.stream().filter(StringUtils::isNotBlank).collect(Collectors.joining(" "));
        // 行为树的 definition 是整棵树的 JSON，节点 id 会把向量带偏，绝不进文本
        String text = buildText(dto.getDisplayName(), dto.getApi(), dto.getDescription(), objectNames);

        OntologySpace space = dto.getOntologySpaceId() == null
                ? null : spaceMapper.selectById(dto.getOntologySpaceId());
        JsonObject row = baseRow(dto.getId(), num(dto.getOntologySpaceId()), dto.getStatus(),
                dto.getDisplayName(), dto.getApi(), text);
        row.addProperty("uid", cut(String.join(",", uids), 256));
        row.addProperty("ontology_names", cut(objectNames, 1024));
        row.addProperty("space_name", space == null ? "" : str(space.getDisplayName()));
        row.addProperty("space_type", space == null ? 0L : num(space.getType()));
        row.addProperty("action_kind", str(dto.getActionKind()));
        row.addProperty("description", cut(dto.getDescription(), 2048));
        return new VectorRow(row, text, "行为[" + dto.getApi() + "]");
    }

    @Override
    public void deleteSpace(long id) {
        deleteById(spaceCollection, id, "空间[" + id + "]");
    }

    @Override
    public void deleteMeta(long id) {
        deleteById(metaCollection, id, "对象[" + id + "]");
    }

    @Override
    public void deleteProperty(long id) {
        deleteById(propertyCollection, id, "属性[" + id + "]");
    }

    @Override
    public void deleteLinkGroup(long id) {
        deleteById(linkCollection, id, "关系[" + id + "]");
    }

    @Override
    public void deleteAction(long id) {
        deleteById(actionCollection, id, "行为[" + id + "]");
    }

    @Override
    public void deleteInstance(String pk) {
        deleteById(instanceCollection, pk, "实例[" + pk + "]");
    }

    @Override
    public void deleteInstancesOfOntology(String ontologyUid) {
        deleteWhere(instanceCollection, eqFilter("ontology_uid", ontologyUid), "对象[" + ontologyUid + "]下的实例向量");
    }

    @Override
    public void deleteInstancesOfSpace(long spaceId) {
        deleteWhere(instanceCollection, "space_id == " + spaceId, "空间[" + spaceId + "]下的实例向量");
    }

    // ------------------------------------------------------------------
    // 全量重灌：同步批量写，刻意不复用上面那条异步单线程队列
    // （异步队列的容量与丢弃策略是为 CDC 突发设计的，全量场景必须精确计数、按批重试）
    // ------------------------------------------------------------------

    @Override
    public boolean isReady() {
        return notReadyReason() == null;
    }

    @Override
    public String notReadyReason() {
        String reason = milvus.disabledReason();
        if (reason != null) {
            return reason;
        }
        if (!embedding.isConfigured()) {
            return "foundry.integration.embedding.base-url / model 未配置";
        }
        return null;
    }

    @Override
    public ReindexCount reindexSpace(List<EsOntologySpaceDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        Set<String> expected = new HashSet<>();
        for (EsOntologySpaceDTO dto : docs) {
            if (dto == null || dto.getId() == null) {
                continue;
            }
            expected.add(String.valueOf(dto.getId()));
            rows.add(spaceRow(dto));
        }
        return reindexAll(spaceCollection, "空间", rows, expected);
    }

    @Override
    public ReindexCount reindexMeta(List<EsOntologyMetaDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        Set<String> expected = new HashSet<>();
        for (EsOntologyMetaDTO dto : docs) {
            if (dto == null || dto.getId() == null) {
                continue;
            }
            expected.add(String.valueOf(dto.getId()));
            rows.add(metaRow(dto));
        }
        return reindexAll(metaCollection, "对象", rows, expected);
    }

    @Override
    public ReindexCount reindexProperty(List<EsOntologyPropertyDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        Set<String> expected = new HashSet<>();
        for (EsOntologyPropertyDTO dto : docs) {
            if (dto == null || dto.getId() == null) {
                continue;
            }
            expected.add(String.valueOf(dto.getId()));
            rows.add(propertyRow(dto));
        }
        return reindexAll(propertyCollection, "属性", rows, expected);
    }

    @Override
    public ReindexCount reindexLinkGroup(List<EsOntologyLinkGroupDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        Set<String> expected = new HashSet<>();
        for (EsOntologyLinkGroupDTO dto : docs) {
            if (dto == null || dto.getId() == null) {
                continue;
            }
            expected.add(String.valueOf(dto.getId()));
            rows.add(linkGroupRow(dto));
        }
        return reindexAll(linkCollection, "关系分组", rows, expected);
    }

    @Override
    public ReindexCount reindexAction(List<OntologyActionCdcDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        Set<String> expected = new HashSet<>();
        for (OntologyActionCdcDTO dto : docs) {
            if (dto == null || dto.getId() == null) {
                continue;
            }
            expected.add(String.valueOf(dto.getId()));
            rows.add(actionRow(dto));
        }
        return reindexAll(actionCollection, "行为", rows, expected);
    }

    @Override
    public ReindexCount reindexInstances(List<EsOntologyInstanceDTO> docs) {
        if (!isReady() || docs == null || docs.isEmpty()) {
            return ReindexCount.ZERO;
        }
        List<VectorRow> rows = new ArrayList<>(docs.size());
        for (EsOntologyInstanceDTO dto : docs) {
            rows.add(instanceRow(dto));
        }
        long[] written = writeBatch(instanceCollection, rows, "实例");
        return new ReindexCount(written[0], 0, written[1], false);
    }

    @Override
    public ReindexCount sweepInstanceOrphans(String ontologyUid, Set<String> expectedPks) {
        if (!isReady() || StringUtils.isBlank(ontologyUid) || expectedPks == null) {
            return ReindexCount.ZERO;
        }
        String filter = eqFilter("ontology_uid", ontologyUid);
        if (filter == null) {
            return ReindexCount.ZERO;
        }
        long[] swept = sweepOrphans(instanceCollection, "对象[" + ontologyUid + "]实例向量",
                filter, expectedPks);
        return new ReindexCount(0, swept[0], 0, swept[1] == 1);
    }

    private ReindexCount reindexAll(String collection, String label,
                                    List<VectorRow> rows, Set<String> expectedPks) {
        long[] written = writeBatch(collection, rows, label);
        long[] swept = sweepOrphans(collection, label, MATCH_ALL_FILTER, expectedPks);
        return new ReindexCount(written[0], swept[0], written[1], swept[1] == 1);
    }

    /**
     * 批量写：一次 {@code embedBatchSize} 条 → 一次 embedding HTTP → 一次 upsert。
     * <p>
     * 全量场景下这是唯一能扛住的形状：逐条 embed 等于逐条 RTT，逐条 upsert 等于逐条 gRPC，
     * 几十万实例会把全量同步拖到不可完成。
     *
     * @return [成功条数, 失败条数]
     */
    private long[] writeBatch(String collection, List<VectorRow> rows, String label) {
        List<VectorRow> valid = new ArrayList<>(rows.size());
        long skipped = 0;
        for (VectorRow row : rows) {
            if (row == null || StringUtils.isBlank(row.text())) {
                skipped++;
                continue;
            }
            valid.add(row);
        }
        if (skipped > 0) {
            log.warn("全量重灌[{}]: {} 条主键缺失或向量文本为空，跳过", label, skipped);
        }
        int batch = Math.max(1, embedBatchSize);
        long written = 0;
        long failed = 0;
        int failedBatches = 0;
        for (int i = 0; i < valid.size(); i += batch) {
            List<VectorRow> chunk = valid.subList(i, Math.min(i + batch, valid.size()));
            try {
                List<List<Float>> vectors = embedding.embedBatch(
                        chunk.stream().map(VectorRow::text).collect(Collectors.toList()));
                List<JsonObject> payload = new ArrayList<>(chunk.size());
                for (int j = 0; j < chunk.size(); j++) {
                    milvus.putVector(chunk.get(j).row(), "embedding", vectors.get(j));
                    payload.add(chunk.get(j).row());
                }
                milvus.upsert(collection, payload);
                written += chunk.size();
            } catch (Exception e) {
                failed += chunk.size();
                failedBatches++;
                // 一批挂通常是 embedding 或 Milvus 整体不通，前 3 批留证据，后面只汇总，别刷爆日志
                if (failedBatches <= 3) {
                    log.warn("全量重灌[{}] 批量写入失败, collection={}, 本批 {} 条, err={}",
                            label, collection, chunk.size(), e.getMessage());
                }
            }
        }
        if (failedBatches > 3) {
            log.warn("全量重灌[{}] 批量写入累计失败 {} 批共 {} 条（明细见前 3 批日志），重跑全量同步即可补齐",
                    label, failedBatches, failed);
        }
        log.info("全量重灌[{}] 向量写入 {} 条, 失败 {} 条, collection={}", label, written, failed, collection);
        return new long[]{written, failed};
    }

    /**
     * 差集清孤儿：捞集合内存量 pk，删掉不在本次期望集合里的。
     * <p>
     * 捞满 {@code SCAN_LIMIT} 就放弃本次清理——残留下次再清，也不能因为只看到前 1 万条
     * 就把 1 万条以外的合法投影当成孤儿删掉。刚写进行还没被 query 读到的行不会出现在存量结果里，
     * 也就不会被误删，所以这个方向对最终一致性是安全的。
     *
     * @return [删除条数, 是否跳过（1=跳过）]
     */
    private long[] sweepOrphans(String collection, String label, String filter, Set<String> expectedPks) {
        List<Map<String, Object>> existing;
        try {
            existing = milvus.query(collection, filter, List.of("pk"), SCAN_LIMIT);
        } catch (Exception e) {
            log.warn("全量重灌[{}] 向量存量扫描失败，本次不清孤儿, collection={}, err={}",
                    label, collection, e.getMessage());
            return new long[]{0, 1};
        }
        if (existing.size() >= SCAN_LIMIT) {
            log.warn("全量重灌[{}] 向量存量达到扫描上限 {}，本次跳过孤儿清理", label, SCAN_LIMIT);
            return new long[]{0, 1};
        }
        List<Object> orphans = new ArrayList<>();
        for (Map<String, Object> doc : existing) {
            Object pk = doc.get("pk");
            if (pk != null && !expectedPks.contains(String.valueOf(pk))) {
                orphans.add(pk);
            }
        }
        long deleted = 0;
        for (int i = 0; i < orphans.size(); i += DELETE_CHUNK) {
            List<Object> chunk = orphans.subList(i, Math.min(i + DELETE_CHUNK, orphans.size()));
            try {
                milvus.deleteByIds(collection, chunk);
                deleted += chunk.size();
            } catch (Exception e) {
                log.warn("全量重灌[{}] 向量孤儿删除失败, collection={}, 本批 {} 条, err={}",
                        label, collection, chunk.size(), e.getMessage());
            }
        }
        if (deleted > 0) {
            log.info("全量重灌[{}] 清理向量孤儿 {} 条, collection={}", label, deleted, collection);
        }
        return new long[]{deleted, 0};
    }

    private JsonObject baseRow(Object pk, long spaceId, Integer status,
                               String displayName, String apiName, String embedText) {
        JsonObject row = milvus.newRow();
        if (pk instanceof Number) {
            row.addProperty("pk", (Number) pk);
        } else {
            row.addProperty("pk", String.valueOf(pk));
        }
        // space_id 是分区键，Milvus 要求非空，取不到就落 0 分区
        row.addProperty("space_id", spaceId);
        row.addProperty("status", num(status));
        row.addProperty("display_name", cut(displayName, 512));
        row.addProperty("api_name", cut(apiName, 512));
        row.addProperty("embed_text", cut(embedText, 4096));
        return row;
    }

    private void write(String collection, VectorRow row) {
        if (row == null) {
            return;
        }
        if (StringUtils.isBlank(row.text())) {
            log.warn("{} 的向量文本为空，跳过写入", row.label());
            return;
        }
        if (!embedding.isConfigured()) {
            // CDC 每条都会走到这里，未配置只提示一次，否则日志会被刷满
            if (noEmbeddingConfigured.compareAndSet(false, true)) {
                log.warn("embedding 服务未配置（foundry.integration.embedding.base-url / model），向量投影跳过写入");
            }
            return;
        }
        submit(row.label(), () -> {
            try {
                List<Float> vector = embedding.embed(row.text());
                milvus.putVector(row.row(), "embedding", vector);
                milvus.upsert(collection, List.of(row.row()));
                log.debug("{} 向量写入成功, collection={}, dim={}", row.label(), collection, vector.size());
            } catch (Exception e) {
                log.warn("{} 向量写入失败, collection={}, err={}", row.label(), collection, e.getMessage());
            }
        });
    }

    private void deleteById(String collection, Object pk, String label) {
        if (!milvus.isEnabled() || pk == null) {
            return;
        }
        submit(label, () -> {
            try {
                milvus.deleteByIds(collection, List.of(pk));
                log.debug("{} 向量删除成功, collection={}", label, collection);
            } catch (Exception e) {
                log.warn("{} 向量删除失败, collection={}, err={}", label, collection, e.getMessage());
            }
        });
    }

    private void deleteWhere(String collection, String filter, String label) {
        if (!milvus.isEnabled() || filter == null) {
            return;
        }
        submit(label, () -> {
            try {
                milvus.deleteByFilter(collection, filter);
                log.info("{} 向量批量删除已提交, collection={}, filter={}", label, collection, filter);
            } catch (Exception e) {
                log.warn("{} 向量批量删除失败, collection={}, err={}", label, collection, e.getMessage());
            }
        });
    }

    /**
     * 投递到向量写侧线程池。
     * <p>
     * 单线程不是保守，是要保证顺序：同一行的"改名写入"和"删除"如果并发落地，
     * 旧向量可能盖掉删除结果，留下删不掉的脏投影。
     */
    private void submit(String label, Runnable task) {
        try {
            vectorExecutor.execute(task);
        } catch (RejectedExecutionException e) {
            long dropped = droppedCount.incrementAndGet();
            if (dropped == 1 || dropped % 100 == 0) {
                log.warn("向量写入队列已满，已丢弃 {} 条（最近丢弃: {}）；丢弃即该条投影缺失，需重灌补齐", dropped, label);
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        vectorExecutor.shutdown();
    }

    /** 参与向量化的文本：拼哪几段由各 *Row 方法决定，空段跳过，整体截断到 4096 */
    private String buildText(String... parts) {
        StringJoinerSupport joiner = new StringJoinerSupport();
        for (String part : parts) {
            joiner.add(part);
        }
        return cut(joiner.get(), 4096);
    }

    private String buildInstanceText(String name) {
        return cut(str(name), 4096);
    }

    /**
     * 行为/关系上挂的对象名：Milvus 没有 join，只能在写入时查主库补进来。
     * 返回顺序与入参一致，缺失的用空串占位。
     */
    private List<String> resolveOntologyNames(List<String> uids) {
        List<String> distinct = uids.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .distinct()
                .limit(MAX_PARENT_NAMES)
                .collect(Collectors.toList());
        if (distinct.isEmpty()) {
            return uids.stream().map(uid -> "").collect(Collectors.toList());
        }
        List<OntologyMeta> metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .select(OntologyMeta::getUniqueIdentifier, OntologyMeta::getDisplayName)
                .in(OntologyMeta::getUniqueIdentifier, distinct));
        List<String> names = new ArrayList<>();
        for (String uid : uids) {
            names.add(metas.stream()
                    .filter(m -> Objects.equals(m.getUniqueIdentifier(), uid))
                    .map(OntologyMeta::getDisplayName)
                    .findFirst().orElse(""));
        }
        return names;
    }

    private List<String> splitUids(String commaText) {
        if (StringUtils.isBlank(commaText)) {
            return List.of();
        }
        return Arrays.stream(commaText.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    /** pk = {schema}.{table}.{ontology_uid}.{主键值}，末段即实例主键值 */
    private String pkValueOf(String pk) {
        int idx = pk.lastIndexOf('.');
        return idx < 0 || idx == pk.length() - 1 ? "" : pk.substring(idx + 1);
    }

    /**
     * 拼过滤条件前的字符校验：unique_identifier 由平台生成，出现引号或反斜杠说明数据被外部写过，
     * 与其拼进表达式冒注入风险，不如跳过并留日志。
     */
    private String eqFilter(String field, String value) {
        if (StringUtils.isBlank(value) || value.contains("\"") || value.contains("\\")) {
            log.warn("向量库批量删除跳过，{} 取值非法: {}", field, value);
            return null;
        }
        return field + " == \"" + value + "\"";
    }

    private String str(String value) {
        return value == null ? "" : value;
    }

    private long num(Number value) {
        return value == null ? 0L : value.longValue();
    }

    /**
     * 按 UTF-8 字节数截断到 {@code maxBytes}。
     * <p>
     * 集合里每个 VarChar 都声明了 max_length，而 Milvus 量的是 UTF-8 字节——中文一条顶三条，
     * 按字符截会让整行写入被拒（一条都灌不进去）。即便服务端实际按字符算，按字节截也只会更短，
     * 不会超限。逐码点累加，避免把一个代理对劈成半个字符。
     */
    private String cut(String value, int maxBytes) {
        if (value == null) {
            return "";
        }
        if (value.getBytes(StandardCharsets.UTF_8).length <= maxBytes) {
            return value;
        }
        int bytes = 0;
        int index = 0;
        while (index < value.length()) {
            int codePoint = value.codePointAt(index);
            int size = bytesOf(codePoint);
            if (bytes + size > maxBytes) {
                break;
            }
            bytes += size;
            index += Character.charCount(codePoint);
        }
        return value.substring(0, index);
    }

    private int bytesOf(int codePoint) {
        if (codePoint < 0x80) {
            return 1;
        }
        if (codePoint < 0x800) {
            return 2;
        }
        return codePoint < 0x10000 ? 3 : 4;
    }

    /** 只为了把多个文本段用空格串起来，避免各处手搓 StringJoiner */
    private static final class StringJoinerSupport {
        private final StringBuilder builder = new StringBuilder();

        void add(String part) {
            if (StringUtils.isBlank(part)) {
                return;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }

        String get() {
            return builder.toString();
        }
    }
}
