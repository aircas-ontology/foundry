package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.param.IntelligentQaHistoryCreateParam;
import com.aircas.ptr.foundry.topic.model.vo.IntelligentQaHistoryVO;
import com.aircas.ptr.foundry.topic.service.IntelligentQaHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "智能问答历史")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/intelligent-qa-history")
public class IntelligentQaHistoryController {

    private final IntelligentQaHistoryService intelligentQaHistoryService;

    @PostMapping
    @Operation(summary = "创建智能问答历史")
    public RestResult<Long> create(@RequestBody @Valid IntelligentQaHistoryCreateParam param) {
        return RestResult.ofData(intelligentQaHistoryService.create(param));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查看未删除的智能问答历史")
    public RestResult<IntelligentQaHistoryVO> get(@PathVariable Long id) {
        return RestResult.ofData(intelligentQaHistoryService.get(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除智能问答历史")
    public RestResult<Void> delete(@PathVariable Long id) {
        intelligentQaHistoryService.delete(id);
        return RestResult.success();
    }

    @GetMapping
    @Operation(summary = "按任务主题编号查询未删除的智能问答历史")
    public RestResult<List<IntelligentQaHistoryVO>> list(
            @RequestParam @NotNull(message = "任务主题编号不能为空") Long taskTopicId) {
        return RestResult.ofData(intelligentQaHistoryService.listByTaskTopic(taskTopicId));
    }
}
