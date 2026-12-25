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
public class OntologyOpenApiSchedulingService extends OntologyOpenApiBaseService {
    public RestResult<?> createScheduling(ActionSchedulingCreateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        requireActionInSpace(param.getSpaceId(), param.getActionApi());
        ontologyActionService.createScheduling(param);
        return RestResult.success();
    }

    public RestResult<?> updateScheduling(ActionSchedulingUpdateParam param) {
        requireWrite(param.getSpaceId(), AuthorizationService.ResourceType.ACTION);
        Integer scheduleSpaceId = scheduleSpaceId(param.getType(), param.getId());
        PreconditionUtils.checkArgument(param.getSpaceId().equals(scheduleSpaceId),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        requireActionInSpace(param.getSpaceId(), param.getActionApi());
        ontologyActionService.updateScheduling(param);
        return RestResult.success();
    }

    public RestResult<?> listScheduling(Integer spaceId, Integer pageNum, Integer pageSize,
                                        String name, com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        return RestResult.ofData(ontologyActionService.listScheduling(pageNum, pageSize, name, type, spaceId));
    }

    public RestResult<?> schedulingDetail(Integer spaceId, Long id,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(ontologyActionService.getSchedulingDetailById(id, type));
    }

    public RestResult<?> deleteScheduling(Integer spaceId,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                          Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.removeScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> startScheduling(Integer spaceId,
                                         com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                         Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.startScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> stopScheduling(Integer spaceId,
                                        com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                        Long id) {
        requireWrite(spaceId, AuthorizationService.ResourceType.ACTION);
        PreconditionUtils.checkArgument(spaceId.equals(scheduleSpaceId(type, id)),
                "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        ontologyActionService.stopScheduling(type, id);
        return RestResult.success();
    }

    public RestResult<?> schedulingResult(Integer spaceId, Long id,
                                          com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                          com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                                          java.util.Date beginTime, java.util.Date endTime,
                                          Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        Integer ownerSpaceId;
        if (com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum.MANUAL.equals(type)) {
            OntologyAction action = ontologyActionService.getById(id);
            PreconditionUtils.checkArgument(action != null, "行为不存在", HttpStatus.NOT_FOUND);
            ownerSpaceId = action.getOntologySpaceId();
        } else {
            ownerSpaceId = scheduleSpaceId(type, id);
        }
        PreconditionUtils.checkArgument(spaceId.equals(ownerSpaceId), "调度不存在或不属于指定空间", HttpStatus.NOT_FOUND);
        return RestResult.ofData(ontologyActionService.getSchedulingResult(id, type, taskStatus,
                beginTime, endTime, pageNum, pageSize));
    }

    public RestResult<?> executeLogs(Integer spaceId, String actionApi,
                                     com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum type,
                                     com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                                     java.util.Date beginTime, java.util.Date endTime,
                                     Integer pageNum, Integer pageSize) {
        requireRead(spaceId, AuthorizationService.ResourceType.ACTION);
        requireActionInSpace(spaceId, actionApi);
        return RestResult.ofData(ontologyActionService.listExecuteLogs(spaceId, actionApi, type,
                taskStatus, beginTime, endTime, pageNum, pageSize));
    }

    public RestResult<?> list(Integer spaceId, Integer page, Integer size, String name, ActionSchedulingTypeEnum type) { return listScheduling(spaceId, page, size, name, type); }
    public RestResult<?> detail(Integer spaceId, Long id, ActionSchedulingTypeEnum type) { return schedulingDetail(spaceId, id, type); }
    public RestResult<?> create(ActionSchedulingCreateParam p) { return createScheduling(p); }
    public RestResult<?> update(ActionSchedulingUpdateParam p) { return updateScheduling(p); }
    public RestResult<?> delete(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return deleteScheduling(spaceId, type, id); }
    public RestResult<?> start(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return startScheduling(spaceId, type, id); }
    public RestResult<?> stop(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return stopScheduling(spaceId, type, id); }
    public RestResult<?> result(Integer spaceId, Long id, ActionSchedulingTypeEnum type, TaskStatusEnum status, Date begin, Date end, Integer page, Integer size) { return schedulingResult(spaceId, id, type, status, begin, end, page, size); }
    public RestResult<?> logs(Integer spaceId, String actionApi, ActionSchedulingTypeEnum type, TaskStatusEnum status, Date begin, Date end, Integer page, Integer size) { return executeLogs(spaceId, actionApi, type, status, begin, end, page, size); }
}
