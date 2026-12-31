package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionStatusEnum;
import com.aircas.ptr.foundry.ontology.model.enums.SpaceTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.po.*;
import com.aircas.ptr.foundry.ontology.model.vo.OverviewCountVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.*;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.OverviewService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

import java.util.List;
import java.util.Objects;

/**
 * @author wangweigang
 * @description 概览service的实现类
 */
@Service
public class OverviewServiceImpl implements OverviewService {

    @Resource
    private OntologyPropertyMapper propertyMapper;

    @Resource
    private OntologyMetaMapper ontologyMetaMapper;

    @Resource
    private OntologyLinkGroupMapper ontologyLinkGroupMapper;

    @Resource
    private OntologyActionMapper ontologyActionMapper;

    @Resource
    private ActionHandleTaskMapper taskMapper;

    @Resource
    private ActionHandleRuleMapper ruleMapper;

    @Resource
    private FunctionMapper functionMapper;

    @Resource
    private OntologyGroupMapper groupMapper;


    @Resource
    private OntologySpaceMapper spaceMapper;

    @Resource
    private AuthorizationService authorizationService;

    @Override
    public OverviewCountVO getCount(Integer type) {
        // spaceCount 按类型统计：0=空间，1=主题/子空间
        var spaceType = SpaceTypeEnum.normalize(type);
        List<Integer> readableSpaceIds = authorizationService.readableSpaceIds(AuthorizationService.ResourceType.SPACE);
        if (readableSpaceIds != null && readableSpaceIds.isEmpty()) {
            return OverviewCountVO.builder()
                    .spaceCount(0)
                    .actionCount(0)
                    .linkCount(0)
                    .propertyCount(0)
                    .groupCount(0)
                    .actionSchedulingCount(0)
                    .functionCount(0)
                    .ontologyCount(0)
                    .build();
        }
        boolean scoped = readableSpaceIds != null;
        int propertyCount;
        if (!scoped) {
            propertyCount = Math.toIntExact(propertyMapper.selectCount(
                    new LambdaQueryWrapper<OntologyProperty>().eq(OntologyProperty::getStatus, Status.ENABLE.getValue())));
        } else {
            List<String> metaIds = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                            .select(OntologyMeta::getUniqueIdentifier)
                            .in(OntologyMeta::getOntologySpaceId, readableSpaceIds))
                    .stream()
                    .map(OntologyMeta::getUniqueIdentifier)
                    .filter(Objects::nonNull)
                    .toList();
            propertyCount = metaIds.isEmpty() ? 0 : Math.toIntExact(propertyMapper.selectCount(
                    new LambdaQueryWrapper<OntologyProperty>()
                            .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                            .in(OntologyProperty::getOntologyUniqueIdentifier, metaIds)));
        }
        return OverviewCountVO.builder()
                .spaceCount(Math.toIntExact(spaceMapper.selectCount(new LambdaQueryWrapper<OntologySpace>()
                        .eq(OntologySpace::getType, spaceType)
                        .in(scoped, OntologySpace::getId, readableSpaceIds))))
                // 行为总数只算已发布的行为、不含行为树（同表存放）；类别为空的历史行为要保留，所以只排 TREE
                .actionCount(Math.toIntExact(ontologyActionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
                        .eq(OntologyAction::getStatus, ActionStatusEnum.PUBLISHED.getValue())
                        .and(w -> w.isNull(OntologyAction::getActionKind)
                                .or().ne(OntologyAction::getActionKind, ActionKindEnum.TREE))
                        .in(scoped, OntologyAction::getOntologySpaceId, readableSpaceIds))))
                .linkCount(Math.toIntExact(ontologyLinkGroupMapper.selectCount(new LambdaQueryWrapper<OntologyLinkGroup>()
                        .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                        .in(scoped, OntologyLinkGroup::getOntologySpaceId, readableSpaceIds))))
                .propertyCount(propertyCount)
                .groupCount(Math.toIntExact(groupMapper.selectCount(new LambdaQueryWrapper<OntologyGroup>()
                        .in(scoped, OntologyGroup::getOntologySpaceId, readableSpaceIds))))
                .actionSchedulingCount(Math.toIntExact(
                        ruleMapper.selectCount(new LambdaQueryWrapper<ActionHandleRule>()
                                .in(scoped, ActionHandleRule::getOntologySpaceId, readableSpaceIds))
                                + taskMapper.selectCount(new LambdaQueryWrapper<ActionHandleTask>()
                                .in(scoped, ActionHandleTask::getOntologySpaceId, readableSpaceIds))))
                .functionCount(Math.toIntExact(functionMapper.selectCount(new LambdaQueryWrapper<Function>()
                        .eq(Function::getStatus, Status.ENABLE.getValue())
                        .in(scoped, Function::getOntologySpaceId, readableSpaceIds))))
                .ontologyCount(Math.toIntExact(ontologyMetaMapper.selectCount(new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                        .in(scoped, OntologyMeta::getOntologySpaceId, readableSpaceIds))))
                .build();
    }
}
