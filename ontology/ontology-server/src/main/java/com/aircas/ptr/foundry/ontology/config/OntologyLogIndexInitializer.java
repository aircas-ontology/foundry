package com.aircas.ptr.foundry.ontology.config;

import com.aircas.ptr.foundry.ontology.model.po.OntologyLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OntologyLogIndexInitializer implements ApplicationRunner {

    private final ElasticsearchOperations elasticsearchOperations;

    @Override
    public void run(ApplicationArguments args) {
        IndexOperations indexOps = null;
        try {
            indexOps = elasticsearchOperations.indexOps(OntologyLog.class);
            if (indexOps.exists()) {
                log.info("操作日志索引已存在，跳过创建");
                return;
            }
            if (indexOps.createWithMapping()) {
                log.info("操作日志索引及字段映射创建成功");
                return;
            }
            if (!indexOps.exists()) {
                log.warn("操作日志索引创建失败，索引仍不存在");
            }
        } catch (Exception e) {
            // 多实例同时启动时，其他实例可能在检查之后创建了索引。
            if (indexOps != null) {
                try {
                    if (indexOps.exists()) {
                        log.info("操作日志索引已由其他实例创建");
                        return;
                    }
                } catch (Exception checkFailure) {
                    e.addSuppressed(checkFailure);
                }
            }
            // 日志索引故障不应阻止原有业务服务启动，后续写入失败会单独记录告警。
            log.warn("初始化操作日志索引失败", e);
        }
    }
}
