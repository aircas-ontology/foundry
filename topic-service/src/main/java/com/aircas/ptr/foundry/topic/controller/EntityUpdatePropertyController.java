package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.param.EntityUpdatePropertyParam;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyTraceVO;
import com.aircas.ptr.foundry.topic.service.EntityUpdatePropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "确认并更新实体属性")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/entity")
public class EntityUpdatePropertyController {

    private final EntityUpdatePropertyService entityUpdatePropertyService;

    @PutMapping("/update_property")
    @Operation(summary = "确认并更新实体属性。一次提交上传文件查出的全部属性，写入历史后按分组调用本体更新")
    public RestResult<Void> updateProperty(@RequestBody @Valid EntityUpdatePropertyParam param) {
        entityUpdatePropertyService.updateProperty(param);
        return RestResult.success();
    }

    @GetMapping("/property_trace")
    @Operation(summary = "按文件回溯实体属性。旧值来自抽取记录，新值来自最近一次确认历史")
    public RestResult<List<EntityPropertyTraceVO>> listTrace(
            @RequestParam @NotNull(message = "文件编号不能为空") Long fileId) {
        return RestResult.ofData(entityUpdatePropertyService.listTrace(fileId));
    }
}
