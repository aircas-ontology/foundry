package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordCreateParam;
import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.EntityPropertyRecord;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyRecordVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface EntityPropertyRecordService extends IService<EntityPropertyRecord> {

    Long create(EntityPropertyRecordCreateParam param);

    void update(EntityPropertyRecordUpdateParam param);

    List<EntityPropertyRecordVO> listRecords();
}
