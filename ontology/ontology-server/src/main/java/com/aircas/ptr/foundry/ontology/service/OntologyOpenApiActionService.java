package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiActionService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> list(OpenApiSpaceQueryParam p, String api, Integer page, Integer size) { return delegate.listActions(p, api, page, size); }
    public RestResult<?> detail(Integer spaceId, String api) { return delegate.actionDetail(spaceId, api); }
    public RestResult<?> create(ActionCreateOrUpdateParam p) { return delegate.createAction(p); }
    public RestResult<?> update(ActionCreateOrUpdateParam p) { return delegate.updateAction(p); }
    public RestResult<?> delete(Integer spaceId, String api) { return delegate.deleteAction(spaceId, api); }
    public RestResult<?> execute(OpenApiActionExecuteParam p) { return delegate.executeAction(p); }
}
