package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiPropertyService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> list(Integer spaceId, String object) { return delegate.listProperties(spaceId, object); }
    public RestResult<?> detailsByObject(Integer spaceId, String object) { return delegate.propertyDetailsByObject(spaceId, object); }
    public RestResult<?> detail(Integer spaceId, String identifier) { return delegate.getProperty(spaceId, identifier); }
    public RestResult<?> create(OntologyPropertyCreateParam param) { return delegate.createProperty(param); }
    public RestResult<?> update(OntologyPropertyUpdateParam param) { return delegate.updateProperty(param); }
    public RestResult<?> delete(Integer spaceId, String identifier) { return delegate.deleteProperty(spaceId, identifier); }
}
