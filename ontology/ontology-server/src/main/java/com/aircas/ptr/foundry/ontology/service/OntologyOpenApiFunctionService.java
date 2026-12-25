package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiFunctionService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> list(OpenApiSpaceQueryParam p, String api, Integer page, Integer size) { return delegate.listFunctions(p, api, page, size); }
    public RestResult<?> listByCondition(FunctionListQueryParam p) { return delegate.listFunctions(p); }
    public RestResult<?> detail(Integer spaceId, String api, String version) { return delegate.functionDetail(spaceId, api, version); }
    public RestResult<?> versions(Integer spaceId, String api) { return delegate.functionVersions(spaceId, api); }
    public RestResult<?> create(FunctionCreateParam p) { return delegate.createFunction(p); }
    public RestResult<?> update(FunctionUpdateParam p) { return delegate.updateFunction(p); }
    public RestResult<?> delete(Integer spaceId, String api, String version) { return delegate.deleteFunction(spaceId, api, version); }
    public RestResult<?> publish(Integer spaceId, String api, String version) { return delegate.publishFunction(spaceId, api, version); }
    public RestResult<?> unpublish(Integer spaceId, String api, String version) { return delegate.unpublishFunction(spaceId, api, version); }
    public RestResult<?> execute(OpenApiFunctionExecuteParam p) { return delegate.executeFunction(p); }
}
