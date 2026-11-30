package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationCheckMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationCheckService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ImplicitRelationCheckServiceImpl extends ServiceImpl<ImplicitRelationCheckMapper, ImplicitRelationCheck>
        implements ImplicitRelationCheckService {

    @Resource
    private ImplicitRelationMapper implicitRelationMapper;

    @Override
    public List<ImplicitRelationCheckVO> listByRelation(Long implicitRelationId) {
        requireImplicitRelation(implicitRelationId);
        return list(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getImplicitRelationId, implicitRelationId)
                .ne(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.IGNORED.getCode())
                .orderByAsc(ImplicitRelationCheck::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Transactional
    @Override
    public void saveCheck(Long id) {
        requireCheck(id);
        updateStatus(id, ImplicitRelationCheckStatusEnum.SAVED.getCode());
    }

    @Transactional
    @Override
    public void ignore(Long id) {
        requireCheck(id);
        updateStatus(id, ImplicitRelationCheckStatusEnum.IGNORED.getCode());
    }

    private void updateStatus(Long id, int status) {
        update(new LambdaUpdateWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getId, id)
                .set(ImplicitRelationCheck::getStatus, status));
    }

    private void requireImplicitRelation(Long implicitRelationId) {
        ImplicitRelation relation = implicitRelationMapper.selectById(implicitRelationId);
        PreconditionUtils.checkNotNull(relation, "隐含关系不存在", HttpStatus.BAD_REQUEST);
    }

    private ImplicitRelationCheck requireCheck(Long id) {
        ImplicitRelationCheck check = getById(id);
        PreconditionUtils.checkNotNull(check, "隐含关系校验不存在", HttpStatus.BAD_REQUEST);
        return check;
    }

    private ImplicitRelationCheckVO toVO(ImplicitRelationCheck check) {
        return ImplicitRelationCheckVO.builder()
                .id(check.getId())
                .implicitRelationId(check.getImplicitRelationId())
                .ontologyFrom(check.getOntologyFrom())
                .entityPrimaryKeyFrom(check.getEntityPrimaryKeyFrom())
                .displayNameFrom(check.getDisplayNameFrom())
                .ontologyTo(check.getOntologyTo())
                .entityPrimaryKeyTo(check.getEntityPrimaryKeyTo())
                .displayNameTo(check.getDisplayNameTo())
                .relationChain(check.getRelationChain())
                .status(check.getStatus())
                .build();
    }
}
