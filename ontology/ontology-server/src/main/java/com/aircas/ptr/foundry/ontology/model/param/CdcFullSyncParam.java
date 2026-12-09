package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Schema(description = "CDC 全量同步参数")
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class CdcFullSyncParam {

    @Schema(name = "syncSpace", description = "是否同步对象空间索引 ontology_space，缺省 true")
    private Boolean syncSpace;

    @Schema(name = "syncMeta", description = "是否同步对象元数据索引 ontology_meta，缺省 true")
    private Boolean syncMeta;

    @Schema(name = "syncProperty", description = "是否同步属性索引 ontology_property，缺省 true")
    private Boolean syncProperty;

    @Schema(name = "syncInstance", description = "是否同步数据湖实例索引 ontology_instance，缺省 true")
    private Boolean syncInstance;

    @Schema(name = "syncGraph", description = "实例同步时是否同步 ArangoDB 图库（节点 + 候选关系边 + 孤儿节点清理），缺省 true；仅在实例同步范围内生效")
    private Boolean syncGraph;

    @Schema(name = "syncLinkGroup", description = "是否同步关系索引 ontology_link_group，缺省 true")
    private Boolean syncLinkGroup;

    @Schema(name = "syncVector", description = "是否把全量数据同步到向量库（Milvus），缺省 true；六个集合一起灌：空间/对象/属性/关系分组/行为/实例，"
            + "其中行为没有 ES 索引，只落向量库。milvus.enabled=false、milvus.uri 或 embedding 未配置时整段跳过（缺哪项见 vectorNote）。"
            + "幂等：按 pk upsert + 差集清孤儿，可反复执行")
    private Boolean syncVector;

    @Schema(name = "ontologyUids", description = "仅同步指定对象（unique_identifier 列表）的实例文档，缺省全部启用对象。仅作用于实例同步")
    private List<String> ontologyUids;

    @Schema(name = "spaceIds", description = "仅同步指定空间（空间 ID 列表）的数据，缺省全部空间。作用于空间、元数据、属性、关系组、实例同步")
    private List<Integer> spaceIds;
}
