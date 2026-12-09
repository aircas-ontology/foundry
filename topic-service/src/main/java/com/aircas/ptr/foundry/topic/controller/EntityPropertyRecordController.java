package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordCreateParam;
import com.aircas.ptr.foundry.topic.model.param.EntityPropertyRecordUpdateParam;
import com.aircas.ptr.foundry.topic.model.vo.EntityPropertyRecordVO;
import com.aircas.ptr.foundry.topic.service.EntityPropertyRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "实体属性记录")
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/entity-property-record")
public class EntityPropertyRecordController {

    private final EntityPropertyRecordService entityPropertyRecordService;

    @PostMapping
    @Operation(summary = "创建实体属性记录")
    public RestResult<Long> create(@RequestBody @Valid EntityPropertyRecordCreateParam param) {
        return RestResult.ofData(entityPropertyRecordService.create(param));
    }

    @PutMapping
    @Operation(summary = "按编号更新实体属性记录")
    public RestResult<Void> update(@RequestBody @Valid EntityPropertyRecordUpdateParam param) {
        entityPropertyRecordService.update(param);
        return RestResult.success();
    }

    @GetMapping
    @Operation(summary = "查询实体属性记录")
    public RestResult<List<EntityPropertyRecordVO>> list() {
        return RestResult.ofData(entityPropertyRecordService.listRecords());
    }
}
