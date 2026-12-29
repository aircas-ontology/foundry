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
public class OntologyOpenApiPropertyService extends OntologyOpenApiBaseService {
    public RestResult<List<OntologyPropertyInfoVO>> listProperties(Integer spaceId, String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.getPropertyInfoByOntologyId(ontologyUniqueIdentifier));
    }

    public RestResult<List<OntologyPropertyDetailVO>> propertyDetailsByObject(Integer spaceId, String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.getPropertyDetailByOntologyId(ontologyUniqueIdentifier));
    }

    public RestResult<OntologyPropertyDetailVO> getProperty(Integer spaceId, String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = requireExistingProperty(uniqueIdentifier);
        requireMetaInSpace(spaceId, property.getOntologyUniqueIdentifier());
        return RestResult.ofData(propertyService.getPropertyDetailById(uniqueIdentifier));
    }

    public RestResult<Void> createProperty(OntologyPropertyCreateParam param) {
        Integer spaceId = metaSpaceId(param.getOntologyIdentifier());
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        propertyService.createProperty(param);
        return RestResult.success();
    }

    public RestResult<Void> updateProperty(OntologyPropertyUpdateParam param) {
        OntologyProperty property = requireExistingProperty(param.getUniqueIdentifier());
        Integer spaceId = metaSpaceId(property.getOntologyUniqueIdentifier());
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        propertyService.updateProperty(param);
        return RestResult.success();
    }

    public RestResult<Void> deleteProperty(Integer spaceId, String uniqueIdentifier) {
        requireWrite(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = requireExistingProperty(uniqueIdentifier);
        requireMetaInSpace(spaceId, property.getOntologyUniqueIdentifier());
        propertyService.deleteProperty(uniqueIdentifier);
        return RestResult.success();
    }
    public RestResult<List<OntologyPropertyInfoVO>> properties(Integer spaceId,
                                    String ontologyUniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        requireMetaInSpace(spaceId, ontologyUniqueIdentifier);
        return RestResult.ofData(propertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                        .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                        .orderByAsc(OntologyProperty::getId))
                .stream().map(DataConverter::convertToPropertyInfoVO).toList());
    }

    public RestResult<OntologyPropertyInfoVO> propertyDetail(Integer spaceId,
                                        String uniqueIdentifier) {
        requireRead(spaceId, AuthorizationService.ResourceType.OBJECT);
        OntologyProperty property = propertyService.getOne(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, uniqueIdentifier)
                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(property != null, "属性不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        requireMetaInSpace(spaceId, property.getOntologyUniqueIdentifier());
        return RestResult.ofData(DataConverter.convertToPropertyInfoVO(property));
    }

    public RestResult<List<OntologyPropertyInfoVO>> list(Integer spaceId, String object) { return listProperties(spaceId, object); }
    public RestResult<List<OntologyPropertyDetailVO>> detailsByObject(Integer spaceId, String object) { return propertyDetailsByObject(spaceId, object); }
    public RestResult<OntologyPropertyDetailVO> detail(Integer spaceId, String identifier) { return getProperty(spaceId, identifier); }
    public RestResult<Void> create(OntologyPropertyCreateParam param) { return createProperty(param); }
    public RestResult<Void> update(OntologyPropertyUpdateParam param) { return updateProperty(param); }
    public RestResult<Void> delete(Integer spaceId, String identifier) { return deleteProperty(spaceId, identifier); }
}
