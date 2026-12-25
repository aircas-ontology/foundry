package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkUpdateParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiRelationService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> byObject(Integer spaceId, String object, String direction) { return delegate.links(spaceId, object, direction); }
    public RestResult<?> detail(Integer spaceId, String identifier) { return delegate.getLink(spaceId, identifier); }
    public RestResult<?> page(Integer spaceId, String name, Integer pageNum, Integer pageSize) { return delegate.listLinks(spaceId, name, pageNum, pageSize); }
    public RestResult<?> create(OntologyLinkCreateParam param) { return delegate.createLink(param); }
    public RestResult<?> update(OntologyLinkUpdateParam param) { return delegate.updateLink(param); }
    public RestResult<?> delete(Integer spaceId, String identifier) { return delegate.deleteLink(spaceId, identifier); }
}
