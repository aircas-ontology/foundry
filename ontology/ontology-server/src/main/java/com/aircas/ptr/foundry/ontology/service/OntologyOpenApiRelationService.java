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
public class OntologyOpenApiRelationService extends OntologyOpenApiBaseService {
    public RestResult<PageResult<OntologyLinkObjectsVO>> listLinks(Integer spaceId, String relationName, Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        return RestResult.ofData(PageResult.of(linkService.pageGetLinkObjects(spaceId, relationName, pageNum, pageSize)));
    }

    public RestResult<OntologyLinkInfoVO> getLink(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = requireExistingLink(uniqueIdentifier);
        PreconditionUtils.checkArgument(spaceId.equals(link.getOntologySpaceId()),
                "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(linkService.getLinkByUniqueIdentifier(uniqueIdentifier));
    }

    public RestResult<IdentifierVO> createLink(OntologyLinkCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.RELATION);
        requireMetaInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifierFrom());
        requireMetaInSpace(param.getSpaceId(), param.getOntologyUniqueIdentifierTo());
        return RestResult.ofData(IdentifierVO.builder()
                .uniqueIdentifier(linkService.createLink(param)).build());
    }

    public RestResult<Void> updateLink(OntologyLinkUpdateParam param) {
        OntologyLinkGroup link = requireExistingLink(param.getUniqueIdentifier());
        requireWrite(link.getOntologySpaceId(), AuthorizationService.ResourceType.RELATION);
        linkService.updateLink(param);
        return RestResult.success();
    }

    public RestResult<Void> deleteLink(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = requireExistingLink(uniqueIdentifier);
        PreconditionUtils.checkArgument(spaceId.equals(link.getOntologySpaceId()),
                "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        linkService.deleteLinkByLinkUniqueIdentifier(uniqueIdentifier);
        return RestResult.success();
    }
    public RestResult<List<OntologyLinkInfoVO>> links(Integer spaceId,
                               String ontologyUniqueIdentifier,
                               String direction) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        OntologyLinkDirectionEnum linkDirection;
        try {
            linkDirection = direction == null || direction.isBlank()
                    ? OntologyLinkDirectionEnum.ALL
                    : OntologyLinkDirectionEnum.valueOf(direction.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("direction 只能为 ALL、FROM 或 TO", ResultCode.PARAM_ERROR,
                    HttpStatus.BAD_REQUEST);
        }
        var links = linkService.getLinksByOntologyUniqueIdentifier(ontologyUniqueIdentifier, linkDirection);
        if (links.isEmpty()) {
            return RestResult.ofData(links);
        }
        Set<String> allowed = linkService.list(new LambdaQueryWrapper<OntologyLinkGroup>()
                        .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                        .in(OntologyLinkGroup::getUniqueIdentifier,
                                links.stream().map(link -> link.getUniqueIdentifier()).toList())
                        .select(OntologyLinkGroup::getUniqueIdentifier))
                .stream().map(OntologyLinkGroup::getUniqueIdentifier).collect(java.util.stream.Collectors.toSet());
        return RestResult.ofData(links.stream()
                .filter(link -> allowed.contains(link.getUniqueIdentifier())).toList());
    }

    public RestResult<OntologyLinkInfoVO> linkDetail(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        OntologyLinkGroup link = linkService.getOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(link != null, "关系不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(linkService.getLinkByUniqueIdentifier(uniqueIdentifier));
    }

    public RestResult<PageResult<OntologyLinkObjectsVO>> pageLinks(Integer spaceId, String relationName, Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.RELATION);
        return RestResult.ofData(PageResult.of(linkService.pageGetLinkObjects(spaceId, relationName, pageNum, pageSize)));
    }

    public RestResult<List<OntologyLinkInfoVO>> byObject(Integer spaceId, String object, String direction) { return links(spaceId, object, direction); }
    public RestResult<OntologyLinkInfoVO> detail(Integer spaceId, String identifier) { return getLink(spaceId, identifier); }
    public RestResult<PageResult<OntologyLinkObjectsVO>> page(Integer spaceId, String name, Integer pageNum, Integer pageSize) { return pageLinks(spaceId, name, pageNum, pageSize); }
    public RestResult<IdentifierVO> create(OntologyLinkCreateParam param) { return createLink(param); }
    public RestResult<Void> update(OntologyLinkUpdateParam param) { return updateLink(param); }
    public RestResult<Void> delete(Integer spaceId, String identifier) { return deleteLink(spaceId, identifier); }
}
