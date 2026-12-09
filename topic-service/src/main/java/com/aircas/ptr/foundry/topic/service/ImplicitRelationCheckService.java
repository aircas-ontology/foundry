package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationCheckQueryParam;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckPageVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationPathVO;
import com.aircas.ptr.foundry.topic.model.vo.SavedRelationCountVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface ImplicitRelationCheckService extends IService<ImplicitRelationCheck> {

    List<ImplicitRelationCheckVO> listByRelation(Long implicitRelationId);

    IPage<ImplicitRelationCheckPageVO> pageData(ImplicitRelationCheckQueryParam param);

    ImplicitRelationPathVO getPaths(Long checkId);

    SavedRelationCountVO countSavedByOntologies(List<String> ontologyUniqueIdentifiers);

    void delete(Long id);

    void deleteByRelation(Long implicitRelationId);

    void saveCheck(Long id);

    void ignore(Long id);
}
