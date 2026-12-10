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
     * 按文件编号回溯已确认的属性。旧值来自抽取记录，新值来自最近一次确认成功的历史。
     */
    List<EntityPropertyTraceVO> trace(Long fileId);
}
