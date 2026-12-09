package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.param.IntelligentQaHistoryCreateParam;
import com.aircas.ptr.foundry.topic.model.po.IntelligentQaHistory;
import com.aircas.ptr.foundry.topic.model.po.TaskTopic;
import com.aircas.ptr.foundry.topic.model.vo.IntelligentQaHistoryVO;
import com.aircas.ptr.foundry.topic.repository.IntelligentQaHistoryMapper;
import com.aircas.ptr.foundry.topic.repository.TaskTopicMapper;
import com.aircas.ptr.foundry.topic.service.IntelligentQaHistoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IntelligentQaHistoryServiceImpl extends ServiceImpl<IntelligentQaHistoryMapper, IntelligentQaHistory>
        implements IntelligentQaHistoryService {

    @Resource
    private TaskTopicMapper taskTopicMapper;

    @Transactional
    @Override
    public Long create(IntelligentQaHistoryCreateParam param) {
        requireTaskTopic(param.getTaskTopicId());
        IntelligentQaHistory history = IntelligentQaHistory.builder()
                .content(param.getContent().trim())
                .taskTopicId(param.getTaskTopicId())
                .dialogueGroupId(param.getDialogueGroupId())
                .returnResult(StringUtils.trimToNull(param.getReturnResult()))
                .deleted(DeletedFlagEnum.NOT_DELETED.getCode())
                .build();
        save(history);
        return history.getId();
    }

    @Override
    public IntelligentQaHistoryVO get(Long id) {
        IntelligentQaHistory history = getOne(new LambdaQueryWrapper<IntelligentQaHistory>()
                .eq(IntelligentQaHistory::getId, id)
                .eq(IntelligentQaHistory::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        return history == null ? IntelligentQaHistoryVO.builder().build() : toVO(history);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        requireHistory(id);
        update(new LambdaUpdateWrapper<IntelligentQaHistory>()
                .eq(IntelligentQaHistory::getId, id)
                .eq(IntelligentQaHistory::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(IntelligentQaHistory::getDeleted, DeletedFlagEnum.DELETED.getCode()));
    }

    @Override
    public List<IntelligentQaHistoryVO> listByTaskTopic(Long taskTopicId) {
        requireTaskTopic(taskTopicId);
        return list(new LambdaQueryWrapper<IntelligentQaHistory>()
                .eq(IntelligentQaHistory::getTaskTopicId, taskTopicId)
                .eq(IntelligentQaHistory::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .orderByDesc(IntelligentQaHistory::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    private void requireTaskTopic(Long taskTopicId) {
        TaskTopic taskTopic = taskTopicMapper.selectOne(new LambdaQueryWrapper<TaskTopic>()
                .eq(TaskTopic::getId, taskTopicId)
                .eq(TaskTopic::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(taskTopic, "任务主题不存在", HttpStatus.BAD_REQUEST);
    }

    private IntelligentQaHistory requireHistory(Long id) {
        IntelligentQaHistory history = getOne(new LambdaQueryWrapper<IntelligentQaHistory>()
                .eq(IntelligentQaHistory::getId, id)
                .eq(IntelligentQaHistory::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
        PreconditionUtils.checkNotNull(history, "智能问答历史不存在", HttpStatus.BAD_REQUEST);
        return history;
    }

    private IntelligentQaHistoryVO toVO(IntelligentQaHistory history) {
        return IntelligentQaHistoryVO.builder()
                .id(history.getId())
                .content(history.getContent())
                .taskTopicId(history.getTaskTopicId())
                .dialogueGroupId(history.getDialogueGroupId())
                .returnResult(history.getReturnResult())
                .deleted(history.getDeleted())
                .createTime(history.getCreateTime())
                .build();
    }
}
