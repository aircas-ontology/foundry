package com.aircas.ptr.foundry.topic.service;

import com.aircas.ptr.foundry.topic.model.param.IntelligentQaHistoryCreateParam;
import com.aircas.ptr.foundry.topic.model.po.IntelligentQaHistory;
import com.aircas.ptr.foundry.topic.model.vo.IntelligentQaHistoryVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface IntelligentQaHistoryService extends IService<IntelligentQaHistory> {

    Long create(IntelligentQaHistoryCreateParam param);

    IntelligentQaHistoryVO get(Long id);

    void delete(Long id);

    List<IntelligentQaHistoryVO> listByTaskTopic(Long taskTopicId);
}
