package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLog;
import com.aircas.ptr.foundry.ontology.service.OntologyLogService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;

@Tag(name = "操作日志")
@RestController
@RequestMapping("/admin/ontology-logs")
@RequiredArgsConstructor
public class OntologyLogController {

    private final OntologyLogService ontologyLogService;

    @GetMapping
    @Operation(summary = "分页查询操作日志")
    public RestResult<IPage<OntologyLog>> page(
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String operationName,
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer spaceId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return RestResult.ofData(ontologyLogService.page(sourceType, resourceType, operationName,
                userId, username, spaceId, status, startTime, endTime, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询操作日志详情")
    public RestResult<OntologyLog> detail(@PathVariable String id) {
        return RestResult.ofData(ontologyLogService.detail(id));
    }
}
