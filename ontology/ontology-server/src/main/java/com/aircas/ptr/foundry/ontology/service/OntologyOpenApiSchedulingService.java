package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OntologyOpenApiSchedulingService {
    private final OntologyOpenApiService delegate;
    public RestResult<?> list(Integer spaceId, Integer page, Integer size, String name, ActionSchedulingTypeEnum type) { return delegate.listScheduling(spaceId, page, size, name, type); }
    public RestResult<?> detail(Integer spaceId, Long id, ActionSchedulingTypeEnum type) { return delegate.schedulingDetail(spaceId, id, type); }
    public RestResult<?> create(ActionSchedulingCreateParam p) { return delegate.createScheduling(p); }
    public RestResult<?> update(ActionSchedulingUpdateParam p) { return delegate.updateScheduling(p); }
    public RestResult<?> delete(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return delegate.deleteScheduling(spaceId, type, id); }
    public RestResult<?> start(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return delegate.startScheduling(spaceId, type, id); }
    public RestResult<?> stop(Integer spaceId, ActionSchedulingTypeEnum type, Long id) { return delegate.stopScheduling(spaceId, type, id); }
    public RestResult<?> result(Integer spaceId, Long id, ActionSchedulingTypeEnum type,
                                com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum status,
                                java.util.Date begin, java.util.Date end, Integer page, Integer size) {
        return delegate.schedulingResult(spaceId, id, type, status, begin, end, page, size);
    }
    public RestResult<?> logs(Integer spaceId, String actionApi, ActionSchedulingTypeEnum type,
                              com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum status,
                              java.util.Date begin, java.util.Date end, Integer page, Integer size) {
        return delegate.executeLogs(spaceId, actionApi, type, status, begin, end, page, size);
    }
}
