package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.CdcFullSyncParam;
import com.aircas.ptr.foundry.ontology.model.vo.CdcFullSyncResultVO;
import com.aircas.ptr.foundry.ontology.service.CdcFullSyncService;
import com.aircas.ptr.foundry.ontology.service.CdcIncrementalSyncService;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CDC同步接口")
@RestController
@RequestMapping("/cdc")
@RequiredArgsConstructor
@Validated
public class CdcSyncController {

    private final CdcFullSyncService cdcFullSyncService;
    private final CdcIncrementalSyncService cdcIncrementalSyncService;
    private final AuthorizationService authorizationService;

    /**
     * CDC 初始化全量同步：以数据库当前内容为准，将主库（空间/对象/属性）与数据湖实例
     * 全量重建到 ES 索引并清理孤儿文档，语义等价 Debezium initial snapshot；
     * 实例段同时把图节点与候选关系边同步到 ArangoDB 并清理图库孤儿节点（{@code syncGraph=false} 可关闭）。
     * <p>
     * 幂等：ES 按主键 _id upsert + 差集清理，图库按「对象+主键」「关系+起终点节点」覆盖，
     * 可安全重复调用；并发保护：同一实例同时只允许一个全量同步，重复触发返回 409。
     */
    @PostMapping("/sync/full")
    @Operation(summary = "CDC初始化全量同步（幂等，含 ArangoDB 节点与候选关系边）")
    public RestResult<CdcFullSyncResultVO> fullSync(@RequestBody(required = false) CdcFullSyncParam param) {
        authorizationService.requireAdmin();
        return RestResult.ofData(cdcFullSyncService.fullSync(param));
    }

    /**
     * CDC 增量同步：仅 upsert 数据到 ES 和 ArangoDB，不做孤儿清理。
     * <p>
     * 适用于两次全量同步之间补漏、或按时间窗口定期触发；可安全地与全量同步交错执行。
     * 并发保护：同一实例同时只允许一个增量同步，重复触发返回 409。
     */
    @PostMapping("/sync/incremental")
    @Operation(summary = "CDC增量同步（仅 upsert，不清理孤儿）")
    public RestResult<CdcFullSyncResultVO> incrementalSync(@RequestBody(required = false) CdcFullSyncParam param) {
        authorizationService.requireAdmin();
        return RestResult.ofData(cdcIncrementalSyncService.incrementalSync(param));
    }
}
