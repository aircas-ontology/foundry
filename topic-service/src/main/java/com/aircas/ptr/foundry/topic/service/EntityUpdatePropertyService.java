package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.baomidou.mybatisplus.spring.service.IService;

public interface EntityUpdatePropertyService extends IService<EntityUpdateProperty> {

    /**
     * 先记录本次确认，记录写入成功后再调用本体更新实体属性。
     */
    void updateProperty(EntityUpdatePropertyParam param);
}
