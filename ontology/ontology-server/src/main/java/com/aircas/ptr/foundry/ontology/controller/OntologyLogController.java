package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLog;
import com.aircas.ptr.foundry.ontology.service.OntologyLogService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
            @RequestParam(required = false) @Parameter(description = "日志来源类型：WEB、MCP、OPENAPI") String sourceType,
            @RequestParam(required = false) @Parameter(description = "资源类型，例如 SPACE、OBJECT、ACTION") String resourceType,
            @RequestParam(required = false) @Parameter(description = "操作名称，支持模糊匹配") String operationName,
            @RequestParam(required = false) @Parameter(description = "操作用户 ID") Integer userId,
            @RequestParam(required = false) @Parameter(description = "操作用户名，支持模糊匹配") String username,
            @RequestParam(required = false) @Parameter(description = "对象空间 ID") Integer spaceId,
            @RequestParam(required = false) @Parameter(description = "操作状态：SUCCESS 成功、FAIL 失败、DENIED 拒绝，大小写不敏感") String status,
            @RequestParam(required = false) @Parameter(description = "开始时间，包含该时间") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime,
            @RequestParam(required = false) @Parameter(description = "结束时间，不包含该时间") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime,
            @RequestParam(defaultValue = "1") @Parameter(description = "页码，从 1 开始", example = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") @Parameter(description = "每页条数，最大 100", example = "20") Integer pageSize) {
        return RestResult.ofData(ontologyLogService.page(sourceType, resourceType, operationName,
                userId, username, spaceId, status, startTime, endTime, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询操作日志详情")
    public RestResult<OntologyLog> detail(
            @PathVariable @Parameter(description = "操作日志 ID") String id) {
        return RestResult.ofData(ontologyLogService.detail(id));
    }
}
