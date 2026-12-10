package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
import com.aircas.ptr.foundry.topic.model.enums.DictStatusEnum;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationCheckQueryParam;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckPageVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.aircas.ptr.foundry.topic.model.vo.RelationInstanceVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationPathItemVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationPathNodeVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationPathVO;
import com.aircas.ptr.foundry.topic.model.vo.SavedRelationCountVO;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationCheckMapper;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationCheckService;
import com.aircas.ptr.foundry.topic.service.support.OntologyEntityLinkClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class ImplicitRelationCheckServiceImpl extends ServiceImpl<ImplicitRelationCheckMapper, ImplicitRelationCheck>
        implements ImplicitRelationCheckService {

    private static final String IMPLICIT_RELATION_TYPE = "implicit_relation_type";

    @Resource
    private ImplicitRelationMapper implicitRelationMapper;

    @Resource
    private OntologyEntityLinkClient ontologyEntityLinkClient;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public List<ImplicitRelationCheckVO> listByRelation(Long implicitRelationId) {
        requireImplicitRelation(implicitRelationId);
        return list(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getImplicitRelationId, implicitRelationId)
                .ne(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.IGNORED.getCode())
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .orderByAsc(ImplicitRelationCheck::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public IPage<ImplicitRelationCheckPageVO> pageData(ImplicitRelationCheckQueryParam param) {
        ImplicitRelationCheckQueryParam query = param == null ? new ImplicitRelationCheckQueryParam() : param;
        int pageNum = query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        return baseMapper.pageData(new Page<>(pageNum, pageSize),
                StringUtils.trimToEmpty(query.getKeyword()),
                ImplicitRelationCheckStatusEnum.IGNORED.getCode(),
                DeletedFlagEnum.NOT_DELETED.getCode());
    }

    @Override
    public ImplicitRelationPathVO getPaths(Long checkId) {
        ImplicitRelationCheck target = requireCheck(checkId);
        ImplicitRelation relation = requireImplicitRelation(target.getImplicitRelationId());
        List<ImplicitRelationCheck> checks = list(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getImplicitRelationId, target.getImplicitRelationId())
                .eq(ImplicitRelationCheck::getEntityPrimaryKeyTo, target.getEntityPrimaryKeyTo())
                .ne(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.IGNORED.getCode())
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .orderByAsc(ImplicitRelationCheck::getId));
        List<ImplicitRelationPathItemVO> paths = new ArrayList<>(checks.size());
        for (int i = 0; i < checks.size(); i++) {
            ImplicitRelationCheck check = checks.get(i);
            List<ImplicitRelationPathNodeVO> nodes = toPathNodes(check.getRelationChain());
            paths.add(ImplicitRelationPathItemVO.builder()
                    .checkId(check.getId())
                    .index(i + 1)
                    .hopCount(Math.max(nodes.size() - 1, 0))
                    .nodes(nodes)
                    .build());
        }
        return ImplicitRelationPathVO.builder()
                .implicitRelationId(target.getImplicitRelationId())
                .ontologyFrom(target.getOntologyFrom())
                .entityPrimaryKeyFrom(target.getEntityPrimaryKeyFrom())
                .displayNameFrom(target.getDisplayNameFrom())
                .ontologyTo(target.getOntologyTo())
                .entityPrimaryKeyTo(target.getEntityPrimaryKeyTo())
                .displayNameTo(target.getDisplayNameTo())
                .relationType(relation.getRelationType())
                .belongSpace(relation.getBelongSpace())
                .pathCount(paths.size())
                .paths(paths)
                .build();
    }

    @Override
    public SavedRelationCountVO countSavedByOntologies(List<String> ontologyUniqueIdentifiers) {
        List<String> identifiers = ontologyUniqueIdentifiers.stream()
                .map(StringUtils::trimToNull)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (identifiers.isEmpty()) {
            return SavedRelationCountVO.builder().total(0L).categories(List.of()).build();
        }
        long total = count(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getStatus, ImplicitRelationCheckStatusEnum.SAVED.getCode())
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .and(wrapper -> wrapper
                        .in(ImplicitRelationCheck::getOntologyFrom, identifiers)
                        .or()
                        .in(ImplicitRelationCheck::getOntologyTo, identifiers)));
        return SavedRelationCountVO.builder()
                .total(total)
                .categories(baseMapper.countSavedCategories(
                        identifiers,
                        IMPLICIT_RELATION_TYPE,
                        ImplicitRelationCheckStatusEnum.SAVED.getCode(),
                        DeletedFlagEnum.NOT_DELETED.getCode(),
                        DictStatusEnum.NORMAL.getCode()))
                .build();
    }

    private List<ImplicitRelationPathNodeVO> toPathNodes(String relationChain) {
        List<String> names = Arrays.stream(StringUtils.defaultString(relationChain).split(","))
                .map(StringUtils::trim)
                .filter(StringUtils::isNotEmpty)
                .toList();
        List<ImplicitRelationPathNodeVO> nodes = new ArrayList<>(names.size());
        for (int i = 0; i < names.size(); i++) {
            String role = i == 0 ? "START" : (i == names.size() - 1 ? "END" : "MIDDLE");
            nodes.add(ImplicitRelationPathNodeVO.builder().nodeRole(role).displayName(names.get(i)).build());
        }
        return nodes;
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ImplicitRelationCheck check = requireCheck(id);
        update(new LambdaUpdateWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getId, check.getId())
                .set(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.DELETED.getCode()));
    }

    @Transactional
    @Override
    public void deleteByRelation(Long implicitRelationId) {
        update(new LambdaUpdateWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getImplicitRelationId, implicitRelationId)
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode())
                .set(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.DELETED.getCode()));
    }

    @Override
    public void saveCheck(Long id) {
        ImplicitRelationCheck check = requireCheck(id);
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(check.getLinkUniqIdentifier()),
                "隐含关系缺少对象关系编号", HttpStatus.BAD_REQUEST);
        boolean reversed = StringUtils.isNotBlank(check.getLinkOntologyFrom())
                && check.getLinkOntologyFrom().equals(check.getOntologyTo())
                && !check.getLinkOntologyFrom().equals(check.getOntologyFrom());
        Object entityFrom = linkEntityKey(reversed ? check.getEntityPrimaryKeyTo() : check.getEntityPrimaryKeyFrom());
        Object entityTo = linkEntityKey(reversed ? check.getEntityPrimaryKeyFrom() : check.getEntityPrimaryKeyTo());
        ontologyEntityLinkClient.updateRelation(check.getLinkUniqIdentifier(), entityFrom, entityTo);
        updateStatus(id, ImplicitRelationCheckStatusEnum.SAVED.getCode());
    }

    private Object linkEntityKey(String entityPrimaryKey) {
        if (entityPrimaryKey != null && entityPrimaryKey.matches("\\d+")) {
            try {
                return Long.valueOf(entityPrimaryKey);
            } catch (NumberFormatException ex) {
                return entityPrimaryKey;
            }
        }
        return entityPrimaryKey;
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

    private ImplicitRelation requireImplicitRelation(Long implicitRelationId) {
        ImplicitRelation relation = implicitRelationMapper.selectById(implicitRelationId);
        PreconditionUtils.checkNotNull(relation, "隐含关系不存在", HttpStatus.BAD_REQUEST);
        return relation;
    }

    private List<RelationInstanceVO> readInstances(String instanceList) {
        if (StringUtils.isBlank(instanceList)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(instanceList, new TypeReference<List<RelationInstanceVO>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private ImplicitRelationCheck requireCheck(Long id) {
        ImplicitRelationCheck check = getOne(new LambdaQueryWrapper<ImplicitRelationCheck>()
                .eq(ImplicitRelationCheck::getId, id)
                .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()));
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
                .instanceList(readInstances(check.getInstanceList()))
                .status(check.getStatus())
                .build();
    }
}
