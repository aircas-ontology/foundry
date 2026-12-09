package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "CDC 全量同步结果")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CdcFullSyncResultVO {

    @Schema(name = "spaceSynced", description = "对象空间索引写入文档数")
    private long spaceSynced;

    @Schema(name = "spaceDeleted", description = "对象空间索引清理的孤儿文档数")
    private long spaceDeleted;

    @Schema(name = "metaSynced", description = "对象元数据索引写入文档数")
    private long metaSynced;

    @Schema(name = "metaDeleted", description = "对象元数据索引清理的孤儿文档数")
    private long metaDeleted;

    @Schema(name = "propertySynced", description = "属性索引写入文档数")
    private long propertySynced;

    @Schema(name = "propertyDeleted", description = "属性索引清理的孤儿文档数")
    private long propertyDeleted;

    @Schema(name = "instanceSynced", description = "实例索引写入文档数")
    private long instanceSynced;

    @Schema(name = "instanceDeleted", description = "实例索引清理的孤儿文档数")
    private long instanceDeleted;

    @Schema(name = "graphNodeSynced", description = "ArangoDB 写入的实例节点数（新建 + 展示名变更）")
    private long graphNodeSynced;

    @Schema(name = "graphNodeDeleted", description = "ArangoDB 清理的孤儿实例节点数（含其相邻关系边）")
    private long graphNodeDeleted;

    @Schema(name = "linkGroupSynced", description = "关系索引写入文档数")
    private long linkGroupSynced;

    @Schema(name = "linkGroupDeleted", description = "关系索引清理的孤儿文档数")
    private long linkGroupDeleted;

    @Schema(name = "vectorSynced", description = "本次写入向量库（Milvus）的条数，六个集合合计；syncVector=false 或向量未启用时为 0")
    private long vectorSynced;

    @Schema(name = "vectorDeleted", description = "本次从向量库清理的孤儿投影条数（库里有、本次全量集合里没有）")
    private long vectorDeleted;

    @Schema(name = "vectorFailed", description = "本次向量写入失败条数；&gt;0 说明投影有缺口，重跑全量同步即可补齐（不影响 ES 结果）")
    private long vectorFailed;

    @Schema(name = "vectorNote", description = "向量段异常说明：整段跳过原因、扫描上限导致孤儿未清理、段异常等；无异常时为 null")
    private String vectorNote;

    @Schema(name = "costMillis", description = "同步耗时（毫秒）")
    private long costMillis;
}
