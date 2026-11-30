package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface ImplicitRelationCheckService extends IService<ImplicitRelationCheck> {

    List<ImplicitRelationCheckVO> listByRelation(Long implicitRelationId);

    void saveCheck(Long id);

    void ignore(Long id);
}
