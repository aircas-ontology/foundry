package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.ActionExecuteLogVO;
import com.aircas.ptr.foundry.ontology.model.vo.ActionSchedulingDetailVO;
import com.aircas.ptr.foundry.ontology.model.vo.ActionSchedulingInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.PageResult;
import com.aircas.ptr.foundry.ontology.model.vo.SchedulingResultVO;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiSchedulingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/** OpenAPI 行为调度接口。所有调度操作都按调度自身的空间归属校验。 */
@Tag(name = "OpenAPI 行为调度")
@SecurityRequirement(name = "X-API-Key")
@RestController
@RequestMapping(value = "/openapi/v1/schedules", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OntologyOpenApiSchedulingController {

    private final OntologyOpenApiSchedulingService openApiService;

    @GetMapping
    @Operation(operationId = "listSchedules", summary = "查询行为调度列表")
    public RestResult<PageResult<ActionSchedulingInfoVO>> list(@RequestParam Integer spaceId,
                                                               @RequestParam(defaultValue = "1") Integer pageNum,
                                                               @RequestParam(defaultValue = "20") Integer pageSize,
                                                               @RequestParam(required = false) String name,
                                                               @RequestParam(required = false) ActionSchedulingTypeEnum type) {
        return openApiService.list(spaceId, pageNum, pageSize, name, type);
    }

    @GetMapping("/detail")
    @Operation(operationId = "getScheduleDetail", summary = "查询行为调度详情")
    public RestResult<ActionSchedulingDetailVO> detail(@RequestParam Integer spaceId, @RequestParam Long id,
                                                       @RequestParam ActionSchedulingTypeEnum type) {
        return openApiService.detail(spaceId, id, type);
    }

    @PostMapping
    @Operation(operationId = "createSchedule", summary = "创建行为调度")
    public RestResult<Void> create(@RequestBody @Valid ActionSchedulingCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping
    @Operation(operationId = "updateSchedule", summary = "修改行为调度")
    public RestResult<Void> update(@RequestBody @Valid ActionSchedulingUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/{type}/{id}")
    @Operation(operationId = "deleteSchedule", summary = "删除行为调度")
    public RestResult<Void> delete(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                                   @PathVariable Long id) {
        return openApiService.delete(spaceId, type, id);
    }

    @PostMapping("/{type}/{id}/start")
    @Operation(operationId = "startSchedule", summary = "启动行为调度")
    public RestResult<Void> start(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                                  @PathVariable Long id) {
        return openApiService.start(spaceId, type, id);
    }

    @PostMapping("/{type}/{id}/stop")
    @Operation(operationId = "stopSchedule", summary = "停止行为调度")
    public RestResult<Void> stop(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                                 @PathVariable Long id) {
        return openApiService.stop(spaceId, type, id);
    }

    @GetMapping("/result")
    @Operation(operationId = "listScheduleResults", summary = "查询行为调度执行结果")
    public RestResult<PageResult<SchedulingResultVO>> result(@RequestParam Integer spaceId, @RequestParam Long id,
                                                             @RequestParam ActionSchedulingTypeEnum type,
                                                             @RequestParam(required = false) TaskStatusEnum taskStatus,
                                                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date beginTime,
                                                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime,
                                                             @RequestParam(defaultValue = "1") Integer pageNum,
                                                             @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.result(spaceId, id, type, taskStatus, beginTime, endTime, pageNum, pageSize);
    }

    @GetMapping("/logs")
    @Operation(operationId = "listExecuteLogs", summary = "查询行为执行日志")
    public RestResult<PageResult<ActionExecuteLogVO>> logs(@RequestParam Integer spaceId, @RequestParam String actionApi,
                                                           @RequestParam(required = false) ActionSchedulingTypeEnum type,
                                                           @RequestParam(required = false) TaskStatusEnum taskStatus,
                                                           @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date beginTime,
                                                           @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime,
                                                           @RequestParam(defaultValue = "1") Integer pageNum,
                                                           @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.logs(spaceId, actionApi, type, taskStatus, beginTime, endTime, pageNum, pageSize);
    }
}
