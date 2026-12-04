package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationCheckStatusEnum;
import com.aircas.ptr.foundry.topic.model.enums.ImplicitRelationStatusEnum;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationCreateParam;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationQueryParam;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationUpdateParam;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelation;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationOverview;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationDetailVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationVO;
import com.aircas.ptr.foundry.topic.repository.ImplicitRelationMapper;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationCheckService;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationOverviewService;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationService;
import com.aircas.ptr.foundry.topic.service.support.ImplicitRelationPathCollector;
import com.aircas.ptr.foundry.topic.service.support.ImplicitRelationPathCollector.RelationHop;
import com.aircas.ptr.foundry.topic.service.support.ImplicitRelationPathCollector.RelationPath;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ImplicitRelationServiceImpl extends ServiceImpl<ImplicitRelationMapper, ImplicitRelation>
        implements ImplicitRelationService {

    @Resource
    private ImplicitRelationPathCollector implicitRelationPathCollector;

    @Resource
    private ImplicitRelationCheckService implicitRelationCheckService;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private ImplicitRelationOverviewService implicitRelationOverviewService;

    @Resource
    private PlatformTransactionManager transactionManager;

    @Override
    public Long create(ImplicitRelationCreateParam param) {
        String ontologyFrom = param.getOntologyFrom().trim();
        String entityPrimaryKeyFrom = param.getEntityPrimaryKeyFrom().trim();
        String displayNameFrom = param.getDisplayNameFrom().trim();
        List<RelationPath> paths = implicitRelationPathCollector.collect(
                linkEntityKey(entityPrimaryKeyFrom), ontologyFrom, displayNameFrom, param.getHopCount());
        Long id = new TransactionTemplate(transactionManager).execute(status -> {
            ImplicitRelation relation = ImplicitRelation.builder()
                    .ontologyFrom(ontologyFrom)
                    .entityPrimaryKeyFrom(entityPrimaryKeyFrom)
                    .displayNameFrom(displayNameFrom)
                    .belongSpace(param.getBelongSpace().trim())
                    .relationType(param.getRelationType().trim())
                    .hopCount(param.getHopCount())
                    .implicitCount(0)
                    .progressStatus(ImplicitRelationStatusEnum.NOT_FOUND.getCode())
                    .creator("admin")
                    .updater("admin")
                    .build();
            save(relation);
            saveChecks(relation.getId(), relation.getCreator(), ontologyFrom, entityPrimaryKeyFrom, displayNameFrom, paths);
            return relation.getId();
        });
        return id;
    }

    private Object linkEntityKey(String entityPrimaryKey) {
        if (entityPrimaryKey.matches("\\d+")) {
            try {
                return Long.valueOf(entityPrimaryKey);
            } catch (NumberFormatException ex) {
                return entityPrimaryKey;
            }
        }
        return entityPrimaryKey;
    }

    private void saveChecks(Long implicitRelationId, String creator, String ontologyFrom,
                            String entityPrimaryKeyFrom, String displayNameFrom, List<RelationPath> paths) {
        if (paths.isEmpty()) {
            return;
        }
        List<ImplicitRelationCheck> checks = paths.stream().map(path -> {
            RelationHop last = path.hops().get(path.hops().size() - 1);
            String relationChain = ImplicitRelationPathCollector.relationChain(displayNameFrom, path.hops());
            return ImplicitRelationCheck.builder()
                    .implicitRelationId(implicitRelationId)
                    .ontologyFrom(ontologyFrom)
                    .entityPrimaryKeyFrom(entityPrimaryKeyFrom)
                    .displayNameFrom(displayNameFrom)
                    .ontologyTo(last.ontologyTo())
                    .entityPrimaryKeyTo(last.entityPrimaryKeyTo())
                    .displayNameTo(last.displayNameTo())
                    .relationChain(relationChain)
                    .instanceList(instanceList(path.hops()))
                    .status(ImplicitRelationCheckStatusEnum.PENDING.getCode())
                    .creator(creator)
                    .build();
        }).toList();
        implicitRelationCheckService.saveBatch(checks);
    }

    private String instanceList(List<RelationHop> hops) {
        List<Map<String, String>> instances = new ArrayList<>();
        String previous = null;
        for (RelationHop hop : hops) {
            previous = addInstance(instances, previous, hop.entityPrimaryKeyFrom(), hop.ontologyFrom());
            previous = addInstance(instances, previous, hop.entityPrimaryKeyTo(), hop.ontologyTo());
        }
        try {
            return objectMapper.writeValueAsString(instances);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private String addInstance(List<Map<String, String>> instances, String previous, String entityPrimaryKey, String ontology) {
        String entity = StringUtils.trimToEmpty(entityPrimaryKey);
        String ontologyId = StringUtils.trimToEmpty(ontology);
        if (entity.isEmpty() && ontologyId.isEmpty()) {
            return previous;
        }
        String current = entity + "|" + ontologyId;
        if (current.equals(previous)) {
            return previous;
        }
        Map<String, String> instance = new LinkedHashMap<>();
        instance.put("entityPrimaryKey", entity);
        instance.put("ontologyUniqueIdentifier", ontologyId);
        instances.add(instance);
        return current;
    }

    @Transactional
    @Override
    public void update(ImplicitRelationUpdateParam param) {
        ImplicitRelation relation = requireRelation(param.getId());
        relation.setOntologyFrom(param.getOntologyFrom().trim());
        relation.setEntityPrimaryKeyFrom(param.getEntityPrimaryKeyFrom().trim());
        relation.setDisplayNameFrom(StringUtils.trimToEmpty(param.getDisplayNameFrom()));
        relation.setBelongSpace(param.getBelongSpace().trim());
        relation.setRelationType(param.getRelationType().trim());
        relation.setHopCount(param.getHopCount());
        relation.setImplicitCount(param.getImplicitCount());
        relation.setProgressStatus(param.getProgressStatus());
        relation.setUpdater(blankToAdmin(param.getUpdater()));
        relation.setUpdateTime(null);
        updateById(relation);
    }

    @Override
    public IPage<ImplicitRelationVO> listRelations(ImplicitRelationQueryParam param) {
        ImplicitRelationQueryParam query = param == null ? new ImplicitRelationQueryParam() : param;
        int pageNum = query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        String keyword = StringUtils.trimToEmpty(query.getKeyword());
        LambdaQueryWrapper<ImplicitRelation> wrapper = new LambdaQueryWrapper<ImplicitRelation>()
                .and(StringUtils.isNotBlank(keyword), w -> w
                        .like(ImplicitRelation::getDisplayNameFrom, keyword)
                        .or().like(ImplicitRelation::getRelationType, keyword)
                        .or().apply("cast(id as varchar) like {0}", "%" + keyword + "%"))
                .orderByAsc(ImplicitRelation::getId);
        Page<ImplicitRelation> page = page(new Page<>(pageNum, pageSize), wrapper);
        Page<ImplicitRelationVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Transactional
    @Override
    public void delete(Long id) {
        requireRelation(id);
        removeById(id);
        implicitRelationCheckService.deleteByRelation(id);
        implicitRelationOverviewService.remove(new LambdaQueryWrapper<ImplicitRelationOverview>()
                .eq(ImplicitRelationOverview::getImplicitRelationId, id));
    }

    @Override
    public ImplicitRelationDetailVO get(Long id) {
        return toDetailVO(requireRelation(id));
    }

    private ImplicitRelation requireRelation(Long id) {
        ImplicitRelation relation = getById(id);
        PreconditionUtils.checkNotNull(relation, "隐含关系不存在", HttpStatus.BAD_REQUEST);
        return relation;
    }

    private String blankToAdmin(String value) {
        return StringUtils.isBlank(value) ? "admin" : value.trim();
    }

    private ImplicitRelationVO toVO(ImplicitRelation relation) {
        return ImplicitRelationVO.builder()
                .id(relation.getId())
                .ontologyFrom(relation.getOntologyFrom())
                .entityPrimaryKeyFrom(relation.getEntityPrimaryKeyFrom())
                .displayNameFrom(relation.getDisplayNameFrom())
                .belongSpace(relation.getBelongSpace())
                .relationType(relation.getRelationType())
                .hopCount(relation.getHopCount())
                .implicitCount(relation.getImplicitCount())
                .progressStatus(relation.getProgressStatus())
                .updateTime(relation.getUpdateTime())
                .build();
    }

    private ImplicitRelationDetailVO toDetailVO(ImplicitRelation relation) {
        return ImplicitRelationDetailVO.builder()
                .id(relation.getId())
                .ontologyFrom(relation.getOntologyFrom())
                .entityPrimaryKeyFrom(relation.getEntityPrimaryKeyFrom())
                .displayNameFrom(relation.getDisplayNameFrom())
                .belongSpace(relation.getBelongSpace())
                .relationType(relation.getRelationType())
                .hopCount(relation.getHopCount())
                .build();
    }
}
