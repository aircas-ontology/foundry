package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.topic.model.enums.DeletedFlagEnum;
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
import com.aircas.ptr.foundry.topic.service.support.OntologyEntityLinkClient;
import com.aircas.ptr.foundry.topic.service.support.OntologyEntityLinkClient.OntologyLink;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@Service
public class ImplicitRelationServiceImpl extends ServiceImpl<ImplicitRelationMapper, ImplicitRelation>
        implements ImplicitRelationService {

    @Resource
    private ImplicitRelationPathCollector implicitRelationPathCollector;

    @Resource
    private OntologyEntityLinkClient ontologyEntityLinkClient;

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
        List<OntologyLink> ontologyLinks = paths.isEmpty()
                ? List.of() : ontologyEntityLinkClient.linksByOntology(ontologyFrom);
        List<KeptPath> keptPaths = keepMatchedPaths(paths, ontologyFrom, param.getRelationType().trim(), ontologyLinks);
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
            saveChecks(relation.getId(), relation.getCreator(), ontologyFrom, entityPrimaryKeyFrom, displayNameFrom, keptPaths);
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

    /**
     * 实体路径的开始、结束对象编号必须与对象关系的开始、结束对象编号一致，才写入校验表。
     */
    private List<KeptPath> keepMatchedPaths(List<RelationPath> paths, String ontologyFrom, String relationType,
                                            List<OntologyLink> ontologyLinks) {
        List<KeptPath> kept = new ArrayList<>();
        for (RelationPath path : paths) {
            RelationHop first = path.hops().get(0);
            RelationHop last = path.hops().get(path.hops().size() - 1);
            String pathOntologyFrom = StringUtils.defaultIfBlank(first.ontologyFrom(), ontologyFrom);
            String pathOntologyTo = StringUtils.trimToEmpty(last.ontologyTo());
            if (StringUtils.isAnyBlank(pathOntologyFrom, pathOntologyTo, last.entityPrimaryKeyTo())) {
                log.info("路径端点不完整，丢弃，ontologyFrom={}，ontologyTo={}", pathOntologyFrom, pathOntologyTo);
                continue;
            }
            OntologyLink link = matchOntologyLink(ontologyLinks, pathOntologyFrom, pathOntologyTo, relationType);
            if (link == null) {
                log.info("对象关系未一一对应，丢弃，ontologyFrom={}，ontologyTo={}", pathOntologyFrom, pathOntologyTo);
                continue;
            }
            log.info("隐含关系保留，ontologyFrom={}，ontologyTo={}，linkUniqIdentifier={}",
                    pathOntologyFrom, pathOntologyTo, link.getUniqueIdentifier());
            kept.add(new KeptPath(path, link));
        }
        log.info("隐含关系过滤完成，原路径{}，保留{}", paths.size(), kept.size());
        return kept;
    }

    private OntologyLink matchOntologyLink(List<OntologyLink> links, String ontologyFrom, String ontologyTo, String relationType) {
        List<OntologyLink> matched = links.stream()
                .filter(link -> StringUtils.isNotBlank(link.getUniqueIdentifier())
                        && ontologyFrom.equals(StringUtils.trimToEmpty(link.getOntologyUniqueIdentifierFrom()))
                        && ontologyTo.equals(StringUtils.trimToEmpty(link.getOntologyUniqueIdentifierTo())))
                .toList();
        if (matched.isEmpty()) {
            return null;
        }
        return matched.stream()
                .filter(link -> relationType.equals(link.getName()) || relationType.equals(link.getApiName()))
                .findFirst()
                .orElse(matched.get(0));
    }

    private void saveChecks(Long implicitRelationId, String creator, String ontologyFrom,
                            String entityPrimaryKeyFrom, String displayNameFrom, List<KeptPath> paths) {
        if (paths.isEmpty()) {
            return;
        }
        List<ImplicitRelationCheck> checks = paths.stream().map(kept -> {
            RelationPath path = kept.path();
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
                    .linkUniqIdentifier(StringUtils.trimToNull(kept.link().getUniqueIdentifier()))
                    .linkOntologyFrom(StringUtils.trimToNull(kept.link().getOntologyUniqueIdentifierFrom()))
                    .status(ImplicitRelationCheckStatusEnum.PENDING.getCode())
                    .creator(creator)
                    .build();
        }).toList();
        implicitRelationCheckService.saveBatch(checks);
    }

    private record KeptPath(RelationPath path, OntologyLink link) {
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
        result.setRecords(toRelationVOs(page.getRecords()));
        return result;
    }

    private List<ImplicitRelationVO> toRelationVOs(List<ImplicitRelation> relations) {
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> ids = relations.stream().map(ImplicitRelation::getId).toList();
        Map<Long, List<Integer>> statuses = new LinkedHashMap<>();
        implicitRelationCheckService.list(new LambdaQueryWrapper<ImplicitRelationCheck>()
                        .select(ImplicitRelationCheck::getImplicitRelationId, ImplicitRelationCheck::getStatus)
                        .in(ImplicitRelationCheck::getImplicitRelationId, ids)
                        .eq(ImplicitRelationCheck::getDeleted, DeletedFlagEnum.NOT_DELETED.getCode()))
                .forEach(check -> statuses.computeIfAbsent(check.getImplicitRelationId(), key -> new ArrayList<>())
                        .add(check.getStatus()));
        return relations.stream()
                .map(relation -> toVO(relation, statuses.getOrDefault(relation.getId(), List.of())))
                .toList();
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

    private ImplicitRelationVO toVO(ImplicitRelation relation, List<Integer> checkStatuses) {
        int implicitCount = (int) checkStatuses.stream()
                .filter(status -> Integer.valueOf(ImplicitRelationCheckStatusEnum.PENDING.getCode()).equals(status)
                        || Integer.valueOf(ImplicitRelationCheckStatusEnum.SAVED.getCode()).equals(status))
                .count();
        int progressStatus;
        if (checkStatuses.isEmpty()) {
            progressStatus = ImplicitRelationStatusEnum.NOT_FOUND.getCode();
        } else if (checkStatuses.stream().noneMatch(status ->
                Integer.valueOf(ImplicitRelationCheckStatusEnum.PENDING.getCode()).equals(status))) {
            progressStatus = ImplicitRelationStatusEnum.FINISHED.getCode();
        } else {
            progressStatus = ImplicitRelationStatusEnum.PENDING.getCode();
        }
        return ImplicitRelationVO.builder()
                .id(relation.getId())
                .ontologyFrom(relation.getOntologyFrom())
                .entityPrimaryKeyFrom(relation.getEntityPrimaryKeyFrom())
                .displayNameFrom(relation.getDisplayNameFrom())
                .belongSpace(relation.getBelongSpace())
                .relationType(relation.getRelationType())
                .hopCount(relation.getHopCount())
                .implicitCount(implicitCount)
                .progressStatus(progressStatus)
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
