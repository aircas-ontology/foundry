package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiObjectService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> spaces(Integer type, String name) { return delegate.spaces(type, name); }
    public RestResult<?> globalSearch(String keyword, Integer searchType, Integer size) { return delegate.globalSearch(keyword, searchType, size); }
    public RestResult<?> list(OpenApiSpaceQueryParam param, Integer pageNum, Integer pageSize) { return delegate.listObjects(param, pageNum, pageSize); }
    public RestResult<?> detail(Integer spaceId, String identifier) { return delegate.getObject(spaceId, identifier); }
    public RestResult<?> create(OpenApiObjectCreateParam param) { return delegate.createObject(param); }
    public RestResult<?> update(OpenApiObjectUpdateParam param) { return delegate.updateObject(param); }
    public RestResult<?> delete(Integer spaceId, String identifier) { return delegate.deleteObject(spaceId, identifier); }
    public RestResult<?> search(Integer spaceId, String keyword, Integer pageNum, Integer pageSize) { return delegate.searchObjects(spaceId, keyword, pageNum, pageSize); }
    public RestResult<?> groups(Integer spaceId) { return delegate.groups(spaceId); }
    public RestResult<?> categories(Integer spaceId) { return delegate.categories(spaceId); }
    public RestResult<?> instances(Integer spaceId, String object, String property, String value, Integer pageNum, Integer pageSize) { return delegate.instances(spaceId, object, property, value, pageNum, pageSize); }
    public RestResult<?> instanceDetail(Integer spaceId, String object, String primaryKey) { return delegate.instanceDetail(spaceId, object, primaryKey); }
}
