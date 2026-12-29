package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.*;
import com.aircas.ptr.foundry.common.exception.*;
import com.aircas.ptr.foundry.common.util.*;
import com.aircas.ptr.foundry.ontology.converter.*;
import com.aircas.ptr.foundry.ontology.context.*;
import com.aircas.ptr.foundry.ontology.model.dto.*;
import com.aircas.ptr.foundry.ontology.model.enums.*;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.*;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class OntologyOpenApiMetaService extends OntologyOpenApiBaseService {
    public RestResult<IdentifierVO> createMeta(OpenApiMetaCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.OBJECT);
        OntologyMetaCreateParam internal = OntologyMetaCreateParam.builder()
                .spaceId(param.getSpaceId())
                .displayName(param.getDisplayName())
                .apiName(param.getApiName())
                .description(param.getDescription())
                .iconUrl(param.getIconUrl())
                .groupIds(param.getGroupIds())
                .parentOntologyUniqueIdentifier(param.getParentOntologyUniqueIdentifier())
                .categoryId(param.getCategoryId())
                .build();
        return RestResult.ofData(IdentifierVO.builder()
                .uniqueIdentifier(metaService.createOntology(internal))
                .build());
    }

    public RestResult<Void> deleteMeta(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireExistingMetaInSpace(spaceId, uniqueIdentifier);
        metaService.deleteOntology(uniqueIdentifier);
        return RestResult.success();
    }

    public RestResult<Void> updateMeta(OntologyUpdateParam param) {
        OntologyMeta meta = requireExistingMeta(param.getOntologyIdentifier());
        requireWrite(meta.getOntologySpaceId(), AuthorizationService.ResourceType.OBJECT);
        metaService.updateMeta(param);
        return RestResult.success();
    }

    public RestResult<Void> updateMeta(OpenApiMetaUpdateParam param) {
        OntologyMeta meta = requireExistingMeta(param.getUniqueIdentifier());
        requireWrite(meta.getOntologySpaceId(), AuthorizationService.ResourceType.OBJECT);
        OntologyUpdateParam internal = OntologyUpdateParam.builder()
                .ontologyIdentifier(param.getUniqueIdentifier())
                .icon(param.getIcon())
                .apiName(param.getApiName())
                .displayName(param.getDisplayName())
                .description(param.getDescription())
                .groupIds(param.getGroupIds())
                .categoryId(param.getCategoryId())
                .build();
        metaService.updateMeta(internal);
        return RestResult.success();
    }
    public RestResult<PageResult<MetaSummary>> listMeta(OpenApiSpaceQueryParam param, Integer pageNum, Integer pageSize) {
        Integer spaceId = param.getSpaceId();
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        var metas = metaService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .select(OntologyMeta::getUniqueIdentifier, OntologyMeta::getOntologySpaceId,
                        OntologyMeta::getDisplayName, OntologyMeta::getApiName, OntologyMeta::getDescription)
                .orderByAsc(OntologyMeta::getId));
        return RestResult.ofData(PageResult.of(metas.convert(meta -> new MetaSummary(
                meta.getUniqueIdentifier(), meta.getOntologySpaceId(), meta.getDisplayName(),
                meta.getApiName(), meta.getDescription()))));
    }

    public RestResult<OntologyMeta> getMeta(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyMeta meta = metaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(meta != null, "对象不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(meta);
    }
    public RestResult<List<OntologySpaceVO>> spaces(Integer type,
                                String name) {
        requireOpenApiKey();
        var spaces = spaceService.querySpace(type == null ? SpaceTypeEnum.SPACE.getValue() : type).stream()
                .filter(space -> name == null || name.isBlank()
                        || name.equals(space.getApiName()) || name.equals(space.getDisplayName()))
                .filter(space -> canReadSpace(space.getSpaceId()))
                .toList();
        return RestResult.ofData(spaces);
    }

    public RestResult<List<OntologyGroupInfoVO>> groups(Integer spaceId) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        return RestResult.ofData(groupService.getGroupBySpaceId(spaceId));
    }

    public RestResult<OntologyCategoryVO> categories(Integer spaceId) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        return RestResult.ofData(categoryService.getCategoryTree(spaceId));
    }

    public RestResult<PageResult<MetaSummary>> searchMeta(Integer spaceId,
                                       String keyword,
                                       Integer pageNum,
                                       Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        var query = new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .select(OntologyMeta::getUniqueIdentifier, OntologyMeta::getOntologySpaceId,
                        OntologyMeta::getApiName, OntologyMeta::getDisplayName,
                        OntologyMeta::getDescription)
                .orderByAsc(OntologyMeta::getId);
        if (keyword != null && !keyword.isBlank()) {
            String search = keyword.trim();
            query.and(w -> w.like(OntologyMeta::getDisplayName, search)
                    .or().like(OntologyMeta::getApiName, search)
                    .or().like(OntologyMeta::getDescription, search));
        }
        return RestResult.ofData(PageResult.of(metaService.page(new Page<>(pageNum, pageSize), query)
                .convert(item -> new MetaSummary(item.getUniqueIdentifier(), item.getOntologySpaceId(),
                        item.getDisplayName(), item.getApiName(), item.getDescription()))));
    }

    public RestResult<PageResult<EntityInfoVO>> instances(Integer spaceId,
                                   String ontologyUniqueIdentifier,
                                   String propertyName,
                                   String propertyValue,
                                   Integer pageNum,
                                   Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(PageResult.of(entityService.getEntities(ontologyUniqueIdentifier,
                propertyName, propertyValue == null || propertyValue.isEmpty() ? null : propertyValue,
                pageNum, pageSize, true)));
    }

    public RestResult<InstanceDetailSummary> instanceDetail(Integer spaceId, String ontologyUniqueIdentifier,
                                        String entityPrimaryKey) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        Set<String> visibleProperties = propertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                        .eq(OntologyProperty::getVisibility, 1)
                        .select(OntologyProperty::getUniqueIdentifier))
                .stream().map(OntologyProperty::getUniqueIdentifier).collect(Collectors.toSet());
        var details = entityService.getEntityDetail(ontologyUniqueIdentifier, entityPrimaryKey);
        PreconditionUtils.checkArgument(details != null && !details.isEmpty(),
                "实例不存在或对象未绑定实例数据", HttpStatus.NOT_FOUND);
        return RestResult.ofData(new InstanceDetailSummary(ontologyUniqueIdentifier, entityPrimaryKey,
                details.stream()
                        .filter(detail -> visibleProperties.contains(detail.getPropertyUniqIdentifier()))
                        .map(this::toInstancePropertySummary).toList()));
    }
    public RestResult<List<GlobalSearchHitVO>> globalSearch(String keyword,
                                      Integer searchType,
                                      Integer size) {
        requireOpenApiKey();
        return RestResult.ofData(globalSearchService.search(new GlobalSearchParam(keyword, searchType, size)));
    }

    public RestResult<PageResult<MetaSummary>> list(OpenApiSpaceQueryParam param, Integer pageNum, Integer pageSize) { return listMeta(param, pageNum, pageSize); }
    public RestResult<OntologyMeta> detail(Integer spaceId, String identifier) { return getMeta(spaceId, identifier); }
    public RestResult<IdentifierVO> create(OpenApiMetaCreateParam param) { return createMeta(param); }
    public RestResult<Void> update(OpenApiMetaUpdateParam param) { return updateMeta(param); }
    public RestResult<Void> delete(Integer spaceId, String identifier) { return deleteMeta(spaceId, identifier); }
    public RestResult<PageResult<MetaSummary>> search(Integer spaceId, String keyword, Integer pageNum, Integer pageSize) { return searchMeta(spaceId, keyword, pageNum, pageSize); }
}
