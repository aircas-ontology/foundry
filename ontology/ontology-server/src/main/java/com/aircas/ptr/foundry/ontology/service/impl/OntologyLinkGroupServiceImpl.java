package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.common.util.IdGenerator;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkDirectionEnum;
import com.aircas.ptr.foundry.ontology.converter.DataConverter;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyActionLink;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkCategory;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkGraphVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkObjectsVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyMetaInfoVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionLinkMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkCategoryMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;



@Service
@Slf4j
public class OntologyLinkGroupServiceImpl extends ServiceImpl<OntologyLinkGroupMapper, OntologyLinkGroup> implements OntologyLinkGroupService {

    @Resource
    private OntologyActionLinkMapper actionLinkMapper;

    @Resource
    private OntologyMetaMapper ontologyMetaMapper;

    @Resource
    private OntologyLinkCategoryMapper ontologyLinkCategoryMapper;

    @Resource
    private EntityService entityService;

    @Override
    @Transactional(value = "mainTransactionManager")
    public String createLink(OntologyLinkCreateParam linkCreateParam) {
        var spaceId = linkCreateParam.getSpaceId();
        PreconditionUtils.checkArgument(spaceId != null, "spaceId is empty", HttpStatus.BAD_REQUEST);

        var fromMeta = ontologyMetaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, linkCreateParam.getOntologyUniqueIdentifierFrom())
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(fromMeta != null, "起点对象不存在或不属于指定空间", HttpStatus.BAD_REQUEST);
        var toMeta = ontologyMetaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, linkCreateParam.getOntologyUniqueIdentifierTo())
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(toMeta != null, "终点对象不存在或不属于指定空间", HttpStatus.BAD_REQUEST);

        // 关系分类选填：提供时必须属于同一空间
        var categoryId = linkCreateParam.getCategoryId();
        if (categoryId != null) {
            var category = ontologyLinkCategoryMapper.selectOne(new LambdaQueryWrapper<OntologyLinkCategory>()
                    .eq(OntologyLinkCategory::getId, categoryId)
                    .eq(OntologyLinkCategory::getOntologySpaceId, spaceId));
            PreconditionUtils.checkArgument(category != null, "关系分类不存在或不属于指定空间：" + categoryId, HttpStatus.BAD_REQUEST);
        }


        var link = OntologyLinkGroup.builder()
                .uniqueIdentifier(IdGenerator.generateUUID())
                .status(Status.ENABLE.getValue())
                .ontologyUniqueIdentifierFrom(linkCreateParam.getOntologyUniqueIdentifierFrom())
                .ontologyUniqueIdentifierTo(linkCreateParam.getOntologyUniqueIdentifierTo())
                .name(linkCreateParam.getName())
                .type(linkCreateParam.getType())
                .categoryId(linkCreateParam.getCategoryId())
                .ontologySpaceId(spaceId)
                .apiName(linkCreateParam.getApiName())
                .description(linkCreateParam.getDescription())
                .build();
        //创建对象间关系
        save(link);
        return link.getUniqueIdentifier();
    }

    @Override
    @Transactional(value = "mainTransactionManager")
    public void updateLink(OntologyLinkUpdateParam param) {
        var link = getOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getUniqueIdentifier, param.getUniqueIdentifier()));
        PreconditionUtils.checkArgument(link != null, "关系不存在：" + param.getUniqueIdentifier(), HttpStatus.BAD_REQUEST);
        PreconditionUtils.checkArgument(link.getOntologySpaceId() != null, "关系未绑定空间", HttpStatus.BAD_REQUEST);
        if (StringUtils.isNotEmpty(param.getName())) {
            link.setName(param.getName());
        }
        if (param.getCategoryId() != null) {
            var category = ontologyLinkCategoryMapper.selectOne(new LambdaQueryWrapper<OntologyLinkCategory>()
                    .eq(OntologyLinkCategory::getId, param.getCategoryId())
                    .eq(OntologyLinkCategory::getOntologySpaceId, link.getOntologySpaceId()));
            PreconditionUtils.checkArgument(category != null,
                    "关系分类不存在或不属于关系所在空间：" + param.getCategoryId(), HttpStatus.BAD_REQUEST);
            link.setCategoryId(param.getCategoryId());
        }
        if (param.getDescription() != null) {
            link.setDescription(param.getDescription());
        }
        updateById(link);
    }

    @Override
    public List<OntologyMetaInfoVO> getLinkedOntology(String ontologyUniqueIdentifier) {
        var links = list(new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, ontologyUniqueIdentifier)
                .or().eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, ontologyUniqueIdentifier));
        if (CollectionUtils.isEmpty(links)) {
            return Lists.newArrayList();
        }
        var ontologyIds = links.stream().flatMap(v -> Stream.of(v.getOntologyUniqueIdentifierFrom(), v.getOntologyUniqueIdentifierTo())).collect(Collectors.toList());
        var metas = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().in(OntologyMeta::getUniqueIdentifier, ontologyIds).eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        return metas.stream().map(DataConverter::convert).collect(Collectors.toList());
    }

    @Override
    public OntologyLinkInfoVO getLinkByUniqueIdentifier(String uniqueIdentifier) {
        var link = getOne(new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier));
        PreconditionUtils.checkArgument(link != null, "关系不存在：" + uniqueIdentifier);
        var ontologyIds = Lists.newArrayList(link.getOntologyUniqueIdentifierFrom(), link.getOntologyUniqueIdentifierTo());
        var metaMap = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().in(OntologyMeta::getUniqueIdentifier, ontologyIds).eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
                .stream().collect(Collectors.toMap(v -> v.getUniqueIdentifier(), v -> v));
        var from = metaMap.get(link.getOntologyUniqueIdentifierFrom());
        var to = metaMap.get(link.getOntologyUniqueIdentifierTo());
        return DataConverter.convert(link, from, to);
    }

    @Override
    public OntologyLinkObjectsVO getLinkObjectsByUniqueIdentifier(String uniqueIdentifier) {
        var link = getOne(new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier));
        PreconditionUtils.checkArgument(link != null, "关系不存在：" + uniqueIdentifier);
        var ontologyIds = Lists.newArrayList(link.getOntologyUniqueIdentifierFrom(), link.getOntologyUniqueIdentifierTo());
        var metaMap = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().in(OntologyMeta::getUniqueIdentifier, ontologyIds))
                .stream().collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v));
        var from = metaMap.get(link.getOntologyUniqueIdentifierFrom());
        var to = metaMap.get(link.getOntologyUniqueIdentifierTo());
        return OntologyLinkObjectsVO.builder()
                .uniqueIdentifier(link.getUniqueIdentifier())
                .name(link.getName())
                .fromObject(from == null ? null : DataConverter.convert(from))
                .toObject(to == null ? null : DataConverter.convert(to))
                .build();
    }

    @Override
    public Page<OntologyLinkObjectsVO> pageGetLinkObjects(Integer spaceId, String relationName, Integer pageNum, Integer pageSize) {
        PreconditionUtils.checkArgument(spaceId != null, "spaceId is empty", HttpStatus.BAD_REQUEST);

        var queryWrapper = new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId);
        if (StringUtils.isNotEmpty(relationName)) {
            queryWrapper.like(OntologyLinkGroup::getName, relationName);
        }
        // 按自增主键倒序而不是 create_time 倒序：create_time 允许为空，PostgreSQL 的 DESC 默认 NULLS FIRST 会把老数据顶到最前
        queryWrapper.orderByDesc(OntologyLinkGroup::getId);

        var pageResult = page(new Page<>(pageNum, pageSize), queryWrapper);
        var result = new Page<OntologyLinkObjectsVO>(pageNum, pageSize);
        result.setTotal(pageResult.getTotal());
        if (CollectionUtils.isEmpty(pageResult.getRecords())) {
            result.setRecords(Lists.newArrayList());
            return result;
        }

        var metaMap = queryMetaMap(pageResult.getRecords());
        result.setRecords(pageResult.getRecords().stream()
                .map(link -> OntologyLinkObjectsVO.builder()
                        .uniqueIdentifier(link.getUniqueIdentifier())
                        .name(link.getName())
                        .fromObject(toObjectVO(metaMap.get(link.getOntologyUniqueIdentifierFrom())))
                        .toObject(toObjectVO(metaMap.get(link.getOntologyUniqueIdentifierTo())))
                        .build())
                .collect(Collectors.toList()));
        return result;
    }

    /** 一次性查出本页关系两端的对象，避免逐条查库 */
    private Map<String, OntologyMeta> queryMetaMap(List<OntologyLinkGroup> links) {
        var idList = links.stream()
                .flatMap(l -> Stream.of(l.getOntologyUniqueIdentifierFrom(), l.getOntologyUniqueIdentifierTo()))
                .filter(StringUtils::isNotEmpty)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(idList)) {
            return Collections.emptyMap();
        }
        return ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().in(OntologyMeta::getUniqueIdentifier, idList))
                .stream().collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v, (a, b) -> a));
    }

    private OntologyMetaInfoVO toObjectVO(OntologyMeta meta) {
        return meta == null ? null : DataConverter.convert(meta);
    }

    @Override
    public List<OntologyLinkInfoVO> getLinksByGroupId(Integer spaceId, String groupId) {
        if (StringUtils.isEmpty(groupId)) {
            var links = list(new LambdaQueryWrapper<OntologyLinkGroup>()
                    .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                    .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
            if (CollectionUtils.isEmpty(links)) {
                return Lists.newArrayList();
            }
            return buildLinkInfo(links);
        }

        var ids = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .like(OntologyMeta::getMetaGroupId, groupId)
                        .eq(OntologyMeta::getOntologySpaceId, spaceId)
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
                .stream().map(v -> v.getUniqueIdentifier()).collect(Collectors.toList());

        if (CollectionUtils.isEmpty(ids)) {
            return Lists.newArrayList();
        }
        var links = list(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .in(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, ids)
                .in(OntologyLinkGroup::getOntologyUniqueIdentifierTo, ids));

        if (CollectionUtils.isEmpty(links)) {
            return Lists.newArrayList();
        }
        return buildLinkInfo(links);
    }

    @Override
    public List<OntologyLinkInfoVO> getByCategoryId(Integer spaceId, Integer categoryId) {
        log.info("[getByCategoryId] received categoryId={}", categoryId);
        var queryWrapper = new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId);
        if (categoryId != null) {
            queryWrapper.eq(OntologyLinkGroup::getCategoryId, categoryId);
        }
        queryWrapper.orderByAsc(OntologyLinkGroup::getId);
        var links = list(queryWrapper);
        if (CollectionUtils.isEmpty(links)) {
            return Lists.newArrayList();
        }
        return buildLinkInfo(links);
    }

    @Override
    public OntologyLinkGraphVO getLinkGraph(Integer spaceId, String ontologyUniqueIdentifier) {
        PreconditionUtils.checkArgument(spaceId != null, "spaceId is empty", HttpStatus.BAD_REQUEST);
        if (StringUtils.isNotEmpty(ontologyUniqueIdentifier)) {
            var meta = ontologyMetaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                    .eq(OntologyMeta::getUniqueIdentifier, ontologyUniqueIdentifier)
                    .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
            PreconditionUtils.checkArgument(meta != null, "无效的对象id", HttpStatus.BAD_REQUEST);
            PreconditionUtils.checkArgument(meta.getOntologySpaceId() != null && meta.getOntologySpaceId().equals(spaceId),
                    "对象不属于该空间", HttpStatus.BAD_REQUEST);
        }

        // 限定在本空间内；传了对象 id 则进一步只取以该对象为端点的关系，否则取空间全部关系
        var queryWrapper = new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId);
        if (StringUtils.isNotEmpty(ontologyUniqueIdentifier)) {
            queryWrapper.and(w -> w.eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, ontologyUniqueIdentifier)
                    .or().eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, ontologyUniqueIdentifier));
        }
        var links = list(queryWrapper);
        if (CollectionUtils.isEmpty(links)) {
            return OntologyLinkGraphVO.builder()
                    .centerUniqueIdentifier(ontologyUniqueIdentifier)
                    .nodes(Lists.newArrayList())
                    .edges(Lists.newArrayList())
                    .build();
        }

        // 收集边两端的对象id，查出节点信息（限制在本空间内）
        var idList = links.stream()
                .flatMap(l -> Stream.of(l.getOntologyUniqueIdentifierFrom(), l.getOntologyUniqueIdentifierTo()))
                .distinct()
                .collect(Collectors.toList());
        var nodes = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .in(OntologyMeta::getUniqueIdentifier, idList)
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                        .eq(OntologyMeta::getOntologySpaceId, spaceId))
                .stream()
                .map(m -> OntologyLinkGraphVO.GraphNode.builder()
                        .uniqueIdentifier(m.getUniqueIdentifier())
                        .displayName(m.getDisplayName())
                        .apiName(m.getApiName())
                        .icon(m.getIcon())
                        .build())
                .collect(Collectors.toList());

        var edges = links.stream()
                .map(l -> OntologyLinkGraphVO.GraphEdge.builder()
                        .uniqueIdentifier(l.getUniqueIdentifier())
                        .name(l.getName())
                        .from(l.getOntologyUniqueIdentifierFrom())
                        .to(l.getOntologyUniqueIdentifierTo())
                        .categoryId(l.getCategoryId())
                        .apiName(l.getApiName())
                        .description(l.getDescription())
                        .build())
                .collect(Collectors.toList());

        return OntologyLinkGraphVO.builder()
                .centerUniqueIdentifier(ontologyUniqueIdentifier)
                .nodes(nodes)
                .edges(edges)
                .build();
    }

    @Override
    public List<OntologyLinkInfoVO> getLinksByOntologyUniqueIdentifier(String ontologyUniqueIdentifier, OntologyLinkDirectionEnum direction) {
        // 口径与 /link/graph 一致：只取有效关系；ALL 用 and(or) 包住两端匹配，避免 or 与其它条件混淆优先级
        var query = new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue());
        switch (direction) {
            case ALL:
                query.and(w -> w.eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, ontologyUniqueIdentifier)
                        .or().eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, ontologyUniqueIdentifier));
                break;
            case FROM:
                query.eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, ontologyUniqueIdentifier);
                break;
            case TO:
                query.eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, ontologyUniqueIdentifier);
                break;
        }
        query.orderByAsc(OntologyLinkGroup::getId);

        var links = list(query);

        if (CollectionUtils.isEmpty(links)) {
            return Lists.newArrayList();
        }
        return buildLinkInfo(links);
    }


    @Override
    @Transactional(value = "mainTransactionManager")
    public void deleteLinkByLinkUniqueIdentifier(String linkUniqIdentifier) {
        var query = new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getUniqueIdentifier, linkUniqIdentifier);
        var link = getOne(query);
        PreconditionUtils.checkArgument(link != null, "无效的关系id", HttpStatus.BAD_REQUEST);
        // 检测是否被行为使用到
        var actions = actionLinkMapper.selectList(new LambdaQueryWrapper<OntologyActionLink>().eq(OntologyActionLink::getOntologyLinkUniqueIdentifier, linkUniqIdentifier));
        PreconditionUtils.checkArgument(CollectionUtils.isEmpty(actions), "该关系被对象的某个行为使用到，不能删除", HttpStatus.FORBIDDEN);
        // 删除对象关系
        remove(query);
        // 删除实体关系
        entityService.deleteRelationsByLinkId(linkUniqIdentifier);
    }


    private List<OntologyLinkInfoVO> buildLinkInfo(List<OntologyLinkGroup> links) {
        var idList = links.stream().flatMap(l -> Stream.of(l.getOntologyUniqueIdentifierFrom(), l.getOntologyUniqueIdentifierTo())).collect(Collectors.toList());

        var metaMap = ontologyMetaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().in(OntologyMeta::getUniqueIdentifier, idList).eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
                .stream().collect(Collectors.toMap(v -> v.getUniqueIdentifier(), v -> v));

        return links.stream().map(link -> {
            var from = metaMap.get(link.getOntologyUniqueIdentifierFrom());
            var to = metaMap.get(link.getOntologyUniqueIdentifierTo());
            return DataConverter.convert(link, from, to);
        }).collect(Collectors.toList());
    }
}
