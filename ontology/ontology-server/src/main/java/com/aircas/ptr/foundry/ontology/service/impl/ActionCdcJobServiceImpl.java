package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.dto.cdc.OntologyActionCdcDTO;
import com.aircas.ptr.foundry.ontology.service.ActionCdcJobService;
import com.aircas.ptr.foundry.ontology.service.VectorSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 行为 CDC：只写 Milvus 投影。
 * <p>
 * 草稿（status=2）也写入，由检索侧按 status 过滤——集合里有 status 标量字段，
 * 在写入侧砍掉草稿会让"发布"这条 u 事件成为唯一的补写来源，一旦漏掉就再也补不回来。
 */
@Slf4j
@Service
public class ActionCdcJobServiceImpl implements ActionCdcJobService {

    @Autowired
    VectorSyncService vectorSyncService;

    @Override
    public void handleCreateCdc(OntologyActionCdcDTO after) {
        if (after == null) {
            return;
        }
        vectorSyncService.syncAction(after);
    }

    @Override
    public boolean handleUpdateCdc(OntologyActionCdcDTO before, OntologyActionCdcDTO after) {
        if (after == null || after.getId() == null) {
            return false;
        }
        vectorSyncService.syncAction(after);
        return true;
    }

    @Override
    public boolean handleDeleteCdc(OntologyActionCdcDTO before) {
        if (before == null || before.getId() == null) {
            return false;
        }
        vectorSyncService.deleteAction(before.getId());
        return true;
    }
}
