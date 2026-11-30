package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationCheckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "隐含关系校验")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/implicit-relation-check")
public class ImplicitRelationCheckController {

    private final ImplicitRelationCheckService implicitRelationCheckService;

    @GetMapping
    @Operation(summary = "按隐含关系编号查询校验列表，不返回已忽略数据")
    public RestResult<List<ImplicitRelationCheckVO>> list(
            @RequestParam @NotNull(message = "隐含关系编号不能为空") Long implicitRelationId) {
        return RestResult.ofData(implicitRelationCheckService.listByRelation(implicitRelationId));
    }

    @PutMapping("/{id}/save")
    @Operation(summary = "保存隐含关系校验，状态更新为已保存")
    public RestResult<Void> save(@PathVariable Long id) {
        implicitRelationCheckService.saveCheck(id);
        return RestResult.success();
    }

    @PutMapping("/{id}/ignore")
    @Operation(summary = "忽略隐含关系校验，状态更新为已忽略")
    public RestResult<Void> ignore(@PathVariable Long id) {
        implicitRelationCheckService.ignore(id);
        return RestResult.success();
    }
}
