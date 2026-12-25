package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiFunctionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiService;

/**
 * 旧测试和二进制调用的兼容适配器。
 * <p>该类没有 Spring Controller 注解，不注册 HTTP 路由；实际 OpenAPI 路由已经拆到六个分类 controller。</p>
 */
class OntologyOpenApiController {
    private final OntologyOpenApiService service;

    OntologyOpenApiController(OntologyOpenApiService service) {
        this.service = service;
    }

    RestResult<?> searchObjects(Integer spaceId, String keyword, Integer pageNum, Integer pageSize) { return service.searchObjects(spaceId, keyword, pageNum, pageSize); }
    RestResult<?> createObject(OpenApiObjectCreateParam param) { return service.createObject(param); }
    RestResult<?> instances(Integer spaceId, String object, String property, String value, Integer page, Integer size) { return service.instances(spaceId, object, property, value, page, size); }
    RestResult<?> propertyDetail(Integer spaceId, String identifier) { return service.propertyDetail(spaceId, identifier); }
    RestResult<?> spaces(Integer type, String name) { return service.spaces(type, name); }
    RestResult<?> links(Integer spaceId, String object, String direction) { return service.links(spaceId, object, direction); }
    RestResult<?> instanceDetail(Integer spaceId, String object, String primaryKey) { return service.instanceDetail(spaceId, object, primaryKey); }
    RestResult<?> linkDetail(Integer spaceId, String identifier) { return service.linkDetail(spaceId, identifier); }
    RestResult<?> listFunctions(OpenApiSpaceQueryParam param, String api, Integer page, Integer size) { return service.listFunctions(param, api, page, size); }
    RestResult<?> listActions(OpenApiSpaceQueryParam param, String api, Integer page, Integer size) { return service.listActions(param, api, page, size); }
    RestResult<?> functionDetail(Integer spaceId, String api, String version) { return service.functionDetail(spaceId, api, version); }
    RestResult<?> actionDetail(Integer spaceId, String api) { return service.actionDetail(spaceId, api); }
}
