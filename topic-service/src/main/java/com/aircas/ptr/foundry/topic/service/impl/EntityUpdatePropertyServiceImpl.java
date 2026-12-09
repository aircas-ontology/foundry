package com.aircas.ptr.foundry.topic.service.impl;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.po.EntityUpdateProperty;
import com.aircas.ptr.foundry.topic.repository.EntityUpdatePropertyMapper;
import com.aircas.ptr.foundry.topic.service.EntityUpdatePropertyService;
import com.aircas.ptr.foundry.topic.service.support.OntologyEntityPropertyClient;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class EntityUpdatePropertyServiceImpl extends ServiceImpl<EntityUpdatePropertyMapper, EntityUpdateProperty>
        implements EntityUpdatePropertyService {

    @Resource
    private OntologyEntityPropertyClient ontologyEntityPropertyClient;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public void updateProperty(EntityUpdatePropertyParam param) {
        param.setDataPrimaryKey(param.getDataPrimaryKey().trim());
        param.setEntityPrimaryKey(param.getEntityPrimaryKey().trim());
        param.setStorageGroup(param.getStorageGroup().trim());
        param.setOntologyIdentifier(param.getOntologyIdentifier().trim());
        param.getProps().forEach(prop -> prop.setPropertyApiName(prop.getPropertyApiName().trim()));
        EntityUpdateProperty record = EntityUpdateProperty.builder()
                .dataPrimaryKey(param.getDataPrimaryKey())
                .entityPrimaryKey(param.getEntityPrimaryKey())
                .storageGroup(param.getStorageGroup())
                .ontologyIdentifier(param.getOntologyIdentifier())
                .props(writeProps(param))
                .success(0)
                .build();
        save(record);
        ontologyEntityPropertyClient.updateProperty(param);
        record.setSuccess(1);
        updateById(record);
    }

    private String writeProps(EntityUpdatePropertyParam param) {
        try {
            return objectMapper.writeValueAsString(param.getProps());
        } catch (Exception ex) {
            throw new BusinessException("属性列表格式不正确", HttpStatus.BAD_REQUEST);
        }
    }
}
