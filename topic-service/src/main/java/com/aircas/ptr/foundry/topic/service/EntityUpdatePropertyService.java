package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyTraceVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface EntityUpdatePropertyService extends IService<EntityUpdateProperty> {

    /**
     * 按文件一次保存全部属性，再按数据主键和存储分组调用本体更新。
     */
    void updateProperty(EntityUpdatePropertyParam param);

    /**
     * 按文件回溯属性。抽取记录为旧值，最近一次成功历史为新值。
     */
    List<EntityPropertyTraceVO> listTrace(Long fileId);
}
