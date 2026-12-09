package com.aircas.ptr.foundry.topic.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.topic.model.param.ImplicitRelationCheckQueryParam;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckPageVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckVO;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationPathVO;
import com.aircas.ptr.foundry.topic.model.vo.SavedRelationCountVO;
import com.aircas.ptr.foundry.topic.service.ImplicitRelationCheckService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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

    @GetMapping("/page")
    @Operation(summary = "分页查询隐含关系数据，不返回已忽略数据")
    public RestResult<IPage<ImplicitRelationCheckPageVO>> page(@Valid ImplicitRelationCheckQueryParam param) {
        return RestResult.ofData(implicitRelationCheckService.pageData(param));
    }

    @GetMapping("/paths")
    @Operation(summary = "查询关系路径，返回起始实体到终止实体的全部路径")
    public RestResult<ImplicitRelationPathVO> paths(
            @RequestParam @NotNull(message = "隐含关系校验编号不能为空") Long checkId) {
        return RestResult.ofData(implicitRelationCheckService.getPaths(checkId));
    }

    @GetMapping("/saved-count")
    @Operation(summary = "按多个对象标识查询已保存的关联关系个数")
    public RestResult<SavedRelationCountVO> savedCount(
            @RequestParam @NotEmpty(message = "对象标识不能为空") List<String> ontologyUniqueIdentifiers) {
        return RestResult.ofData(implicitRelationCheckService.countSavedByOntologies(ontologyUniqueIdentifiers));
    }

    @DeleteMapping
    @Operation(summary = "逻辑删除隐含关系数据")
    public RestResult<Void> delete(@RequestParam @NotNull(message = "隐含关系校验编号不能为空") Long id) {
        implicitRelationCheckService.delete(id);
        return RestResult.success();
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
