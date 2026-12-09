package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationOverviewTypeEnum;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationOverviewCreateParam;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationOverviewUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationOverview;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationOverviewStatVO;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationCheckMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationOverviewMapper;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationOverviewService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ImplicitRelationOverviewServiceImpl extends ServiceImpl<ImplicitRelationOverviewMapper, ImplicitRelationOverview>
        implements ImplicitRelationOverviewService {

    @Resource
    private ImplicitRelationMapper implicitRelationMapper;

    @Resource
    private ImplicitRelationCheckMapper implicitRelationCheckMapper;

    @Transactional
    @Override
    public Long create(ImplicitRelationOverviewCreateParam param) {
        requireImplicitRelation(param.getImplicitRelationId());
        ImplicitRelationOverview overview = ImplicitRelationOverview.builder()
                .implicitRelationId(param.getImplicitRelationId())
                .relationType(param.getRelationType().trim())
                .name(param.getName().trim())
                .quantity(param.getQuantity())
                .creator(StringUtils.isBlank(param.getCreator()) ? "admin" : param.getCreator().trim())
                .build();
        save(overview);
        return overview.getId();
    }

    @Transactional
    @Override
    public void update(ImplicitRelationOverviewUpdateParam param) {
        ImplicitRelationOverview overview = getById(param.getId());
        PreconditionUtils.checkNotNull(overview, "隐含关系总览统计不存在", HttpStatus.BAD_REQUEST);
        requireImplicitRelation(param.getImplicitRelationId());
        overview.setImplicitRelationId(param.getImplicitRelationId());
        overview.setRelationType(param.getRelationType().trim());
        overview.setName(param.getName().trim());
        overview.setQuantity(param.getQuantity());
        updateById(overview);
    }

    @Override
    public List<ImplicitRelationOverviewStatVO> listStats() {
        int pending = 0;
        int saved = 0;
        int ignored = 0;
        for (ImplicitRelationCheck check : implicitRelationCheckMapper.selectList(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .select(ImplicitRelationCheck::getStatus))) {
            if (check.getStatus() == null) {
                continue;
            }
            if (check.getStatus() == ImplicitRelationCheckStatusEnum.PENDING.getCode()) {
                pending++;
            } else if (check.getStatus() == ImplicitRelationCheckStatusEnum.SAVED.getCode()) {
                saved++;
            } else if (check.getStatus() == ImplicitRelationCheckStatusEnum.IGNORED.getCode()) {
                ignored++;
            }
        }
        return List.of(
                stat(ImplicitRelationOverviewTypeEnum.FOUND_TASK, 0),
                stat(ImplicitRelationOverviewTypeEnum.FOUND_RELATION, 0),
                stat(ImplicitRelationOverviewTypeEnum.PENDING, pending),
                stat(ImplicitRelationOverviewTypeEnum.SAVED, saved),
                stat(ImplicitRelationOverviewTypeEnum.IGNORED, ignored));
    }

    private ImplicitRelationOverviewStatVO stat(ImplicitRelationOverviewTypeEnum type, int quantity) {
        return ImplicitRelationOverviewStatVO.builder()
                .relationType(String.valueOf(type.getCode()))
                .name(type.getLabel())
                .quantity(quantity)
                .build();
    }

    private void requireImplicitRelation(Long implicitRelationId) {
        ImplicitRelation relation = implicitRelationMapper.selectById(implicitRelationId);
        PreconditionUtils.checkNotNull(relation, "隐含关系不存在", HttpStatus.BAD_REQUEST);
    }
}
