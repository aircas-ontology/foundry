package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiSchedulingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;

/** OpenAPI 行为调度接口。所有调度操作都按调度自身的空间归属校验。 */
@Tag(name = "OpenAPI 行为调度")
@RestController
@RequestMapping("/openapi/v1/schedules")
@RequiredArgsConstructor
public class OntologyOpenApiSchedulingController {

    private final OntologyOpenApiSchedulingService openApiService;

    @GetMapping
    @Operation(summary = "查询行为调度列表")
    public RestResult<?> list(@RequestParam Integer spaceId,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize,
                              @RequestParam(required = false) String name,
                              @RequestParam(required = false) ActionSchedulingTypeEnum type) {
        return openApiService.list(spaceId, pageNum, pageSize, name, type);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询行为调度详情")
    public RestResult<?> detail(@RequestParam Integer spaceId, @RequestParam Long id,
                                @RequestParam ActionSchedulingTypeEnum type) {
        return openApiService.detail(spaceId, id, type);
    }

    @PostMapping
    @Operation(summary = "创建行为调度")
    public RestResult<?> create(@RequestBody @Valid ActionSchedulingCreateParam param) {
        return openApiService.create(param);
    }

    @PutMapping
    @Operation(summary = "修改行为调度")
    public RestResult<?> update(@RequestBody @Valid ActionSchedulingUpdateParam param) {
        return openApiService.update(param);
    }

    @DeleteMapping("/{type}/{id}")
    @Operation(summary = "删除行为调度")
    public RestResult<?> delete(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                                @PathVariable Long id) {
        return openApiService.delete(spaceId, type, id);
    }

    @PostMapping("/{type}/{id}/start")
    @Operation(summary = "启动行为调度")
    public RestResult<?> start(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                               @PathVariable Long id) {
        return openApiService.start(spaceId, type, id);
    }

    @PostMapping("/{type}/{id}/stop")
    @Operation(summary = "停止行为调度")
    public RestResult<?> stop(@RequestParam Integer spaceId, @PathVariable ActionSchedulingTypeEnum type,
                              @PathVariable Long id) {
        return openApiService.stop(spaceId, type, id);
    }

    @GetMapping("/result")
    @Operation(summary = "查询行为调度执行结果")
    public RestResult<?> result(@RequestParam Integer spaceId, @RequestParam Long id,
                                @RequestParam ActionSchedulingTypeEnum type,
                                @RequestParam(required = false) com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                                @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") java.util.Date beginTime,
                                @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") java.util.Date endTime,
                                @RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.result(spaceId, id, type, taskStatus, beginTime, endTime, pageNum, pageSize);
    }

    @GetMapping("/logs")
    @Operation(summary = "查询行为执行日志")
    public RestResult<?> logs(@RequestParam Integer spaceId, @RequestParam String actionApi,
                              @RequestParam(required = false) ActionSchedulingTypeEnum type,
                              @RequestParam(required = false) com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum taskStatus,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") java.util.Date beginTime,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") java.util.Date endTime,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "20") Integer pageSize) {
        return openApiService.logs(spaceId, actionApi, type, taskStatus, beginTime, endTime, pageNum, pageSize);
    }
}
