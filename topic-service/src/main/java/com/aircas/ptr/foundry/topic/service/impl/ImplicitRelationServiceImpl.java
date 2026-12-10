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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
                ? List.of() : collectOntologyLinks(ontologyFrom, param.getHopCount());
        List<KeptPath> keptPaths = keepImplicitPaths(
                paths, ontologyFrom, entityPrimaryKeyFrom, param.getRelationType().trim(), ontologyLinks);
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
     * 从创建时传入的开始对象出发，按跳数逐层查询对象关系。
     * 跳数是递归层数：1 只查开始对象，2 再查相邻对象，以此类推。
     */
    private List<OntologyLink> collectOntologyLinks(String ontologyFrom, int hopCount) {
        if (hopCount <= 0 || StringUtils.isBlank(ontologyFrom)) {
            return List.of();
        }
        List<OntologyLink> links = new ArrayList<>();
        Set<String> queried = new LinkedHashSet<>();
        List<String> current = List.of(ontologyFrom);
        for (int layer = 1; layer <= hopCount && !current.isEmpty(); layer++) {
            List<String> next = new ArrayList<>();
            for (String ontologyId : current) {
                if (!queried.add(ontologyId)) {
                    continue;
                }
                log.info("递归查询对象关系，第{}层，ontologyUniqueIdentifier={}", layer, ontologyId);
                List<OntologyLink> layerLinks = ontologyEntityLinkClient.linksByOntology(ontologyId);
                log.info("递归查询对象关系结果，第{}层，ontologyUniqueIdentifier={}，条数={}",
                        layer, ontologyId, layerLinks.size());
                links.addAll(layerLinks);
                if (layer >= hopCount) {
                    continue;
                }
                for (OntologyLink link : layerLinks) {
                    addNeighbor(next, ontologyId, link.getOntologyUniqueIdentifierFrom());
                    addNeighbor(next, ontologyId, link.getOntologyUniqueIdentifierTo());
                }
            }
            current = next.stream().distinct().toList();
        }
        return links;
    }

    private void addNeighbor(List<String> next, String current, String neighbor) {
        if (StringUtils.isNotBlank(neighbor) && !neighbor.equals(current)) {
            next.add(neighbor);
        }
    }

    /**
     * 两端实体已经有关联，或开始对象与结束对象在对象关系中没有直接联系的路径，不进入校验表。
     */
    private List<KeptPath> keepImplicitPaths(List<RelationPath> paths, String ontologyFrom, String entityPrimaryKeyFrom,
                                             String relationType, List<OntologyLink> ontologyLinks) {
        List<KeptPath> kept = new ArrayList<>();
        for (RelationPath path : paths) {
            RelationHop first = path.hops().get(0);
            RelationHop last = path.hops().get(path.hops().size() - 1);
            String pathOntologyFrom = StringUtils.defaultIfBlank(first.ontologyFrom(), ontologyFrom);
            String pathOntologyTo = last.ontologyTo();
            String pathEntityTo = last.entityPrimaryKeyTo();
            if (StringUtils.isAnyBlank(pathOntologyFrom, pathOntologyTo, pathEntityTo)) {
                log.info("路径端点不完整，丢弃，ontologyFrom={}，ontologyTo={}，entityPrimaryKeyTo={}",
                        pathOntologyFrom, pathOntologyTo, pathEntityTo);
                continue;
            }
            if (ontologyEntityLinkClient.hasLinkBetween(pathOntologyFrom, linkEntityKey(entityPrimaryKeyFrom),
                    pathOntologyTo, linkEntityKey(pathEntityTo))) {
                log.info("实体间已有关联，丢弃，ontologyFrom={}，entityPrimaryKeyFrom={}，ontologyTo={}，entityPrimaryKeyTo={}",
                        pathOntologyFrom, entityPrimaryKeyFrom, pathOntologyTo, pathEntityTo);
                continue;
            }
            OntologyLink link = matchOntologyLink(ontologyLinks, pathOntologyFrom, pathOntologyTo, relationType);
            if (link == null || StringUtils.isBlank(link.getUniqueIdentifier())) {
                log.info("对象之间未建立联系，丢弃，ontologyFrom={}，ontologyTo={}", pathOntologyFrom, pathOntologyTo);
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
                .filter(link -> sameOntologyPair(link, ontologyFrom, ontologyTo))
                .toList();
        if (matched.isEmpty()) {
            return null;
        }
        OntologyLink chosen = matched.stream()
                .filter(link -> relationType.equals(link.getName()) || relationType.equals(link.getApiName()))
                .findFirst()
                .orElseGet(() -> matched.stream()
                        .filter(link -> ontologyFrom.equals(link.getOntologyUniqueIdentifierFrom())
                                && ontologyTo.equals(link.getOntologyUniqueIdentifierTo()))
                        .findFirst()
                        .orElse(matched.get(0)));
        return chosen;
    }

    private boolean sameOntologyPair(OntologyLink link, String ontologyFrom, String ontologyTo) {
        String from = StringUtils.trimToEmpty(link.getOntologyUniqueIdentifierFrom());
        String to = StringUtils.trimToEmpty(link.getOntologyUniqueIdentifierTo());
        return (ontologyFrom.equals(from) && ontologyTo.equals(to))
                || (ontologyFrom.equals(to) && ontologyTo.equals(from));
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
