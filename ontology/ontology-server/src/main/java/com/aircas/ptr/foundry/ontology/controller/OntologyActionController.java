package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.controller.validator.OntologyIdVerify;
import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum;
import com.aircas.ptr.foundry.ontology.model.param.ActionCreateOrUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionTestParam;
import com.aircas.ptr.foundry.ontology.model.param.BasicFunctionCommonPropertyParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.TreeBatchExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.TreeExecuteParam;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.aircas.ptr.foundry.ontology.service.OntologyActionService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;


@Tag(name = "对象行为")
@RestController
@RequestMapping("/action")
public class OntologyActionController {

    @Resource
    private OntologyActionService ontologyActionService;


    @Operation(summary = "新增行为")
    @PostMapping("")
    public RestResult createAction(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        ontologyActionService.createAction(param);
        return RestResult.success();
    }


    @Operation(summary = "编辑行为")
    @PutMapping("")
    public RestResult updateAction(@RequestBody @Valid ActionCreateOrUpdateParam param) {
        //已经被行为调度的行为不可直接编辑，需要先暂停调度
        ontologyActionService.updateAction(param);
        return RestResult.success();
    }

    @Operation(summary = "发布行为（草稿 -> 已发布，发布后对智能体和调度可用；行为树同样走这里，发布前会重校验整树定义）")
    @PutMapping("/publish")
    public RestResult publishAction(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                                    @RequestParam(required = true, name = "actionApi") @Parameter(description = "行为api") String actionApi) {
        ontologyActionService.publishAction(ontologySpaceId, actionApi);
        return RestResult.success();
    }

    @Operation(summary = "撤回发布（已发布 -> 草稿，行为树的下线同样走这里）")
    @PutMapping("/unpublish")
    public RestResult unpublishAction(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                                      @RequestParam(required = true, name = "actionApi") @Parameter(description = "行为api") String actionApi) {
        ontologyActionService.unpublishAction(ontologySpaceId, actionApi);
        return RestResult.success();
    }


    @Operation(summary = "依据actionApi删除行为")
    @DeleteMapping("")
    public RestResult delete(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                             @RequestParam(required = true, name = "actionApi") @Parameter(description = "行为api") String actionApi) {
        //已经被行为调度的行为不可直接编辑，需要先暂停调度
        ontologyActionService.deleteActionByApi(ontologySpaceId, actionApi);
        return RestResult.success();
    }

    @Operation(summary = "分页获取行为列表（支持按空间、对象、分类、关键词、类别和状态筛选）")
    @GetMapping("/list")
    public RestResult<Page<OntologyActionInfoVO>> pageGetActionByOntologyId(@RequestParam(required = false, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                                                                            @RequestParam(required = false, name = "ontologyId") @Parameter(description = "对象唯一标识符") String ontologyId,
                                                                            @RequestParam(required = false, name = "categoryId") @Parameter(description = "行为分类id") Integer categoryId,
                                                                            @RequestParam(required = false, name = "keyword") @Parameter(description = "关键词：行为名称、算子或描述") String keyword,
                                                                            @RequestParam(required = false, name = "status") @Parameter(description = "行为状态：2 草稿，1 已发布，不传查全部") Integer status,
                                                                            @RequestParam(required = false, name = "actionKind") @Parameter(description = "行为类别：BASE/APPLICATION/TREE，不传查全部") ActionKindEnum actionKind,
                                                                            @RequestParam(required = false, name = "actionKinds") @Parameter(description = "行为类别多选：BASE/APPLICATION/TREE；与 actionKind 同时传时合并，不传查全部") List<ActionKindEnum> actionKinds,
                                                                            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                                                                            @RequestParam(required = false, defaultValue = "10") Integer pageSize) {

        // 单值和多选两个入口都支持，避免调用方按 actionKind 传时被静默忽略
        var kinds = Stream.concat(
                        actionKind == null ? Stream.<ActionKindEnum>empty() : Stream.of(actionKind),
                        actionKinds == null ? Stream.<ActionKindEnum>empty() : actionKinds.stream())
                .distinct().toList();
        return RestResult.ofData(ontologyActionService.pageGetActionByOntologyId(ontologySpaceId, ontologyId, categoryId, keyword, status, kinds, pageNum, pageSize));
    }

    @Operation(summary = "主题新建：按属性、关系、对象和函数查询已发布行为",
            description = "四个维度至少传一个，传了的维度取交集（同维度多值任一命中）。对象、属性、关系对两类行为都生效；"
                    + "应用行为还必须由函数编号命中，不传函数编号时只返回基础行为。同一行为只返回一条")
    @GetMapping("/selectable")
    public RestResult<List<OntologyActionInfoVO>> listSelectableActions(
            @RequestParam(name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
            @RequestParam(required = false, name = "ontologyIdentifiers") @Parameter(description = "对象编号，可重复传参或逗号分隔") List<String> ontologyIdentifiers,
            @RequestParam(required = false, name = "functionApis") @Parameter(description = "函数编号（函数api），可重复传参或逗号分隔") List<String> functionApis,
            @RequestParam(required = false, name = "propertyIdentifiers") @Parameter(description = "属性编号（属性唯一标识），可重复传参或逗号分隔；行为引用到其中任一属性才算命中") List<String> propertyIdentifiers,
            @RequestParam(required = false, name = "linkIdentifiers") @Parameter(description = "关系编号（关系唯一标识），可重复传参或逗号分隔；行为绑定到其中任一关系才算命中") List<String> linkIdentifiers) {
        return RestResult.ofData(ontologyActionService.listSelectableActions(ontologySpaceId, ontologyIdentifiers, functionApis,
                propertyIdentifiers, linkIdentifiers));
    }


    @Operation(summary = "反查引用了给定行为的行为树（主题创建用：按已选行为带出依赖它的树）",
            description = "行为按 id 或 api 定位，两者合并；只返回节点里绑定了这些行为的行为树，并回传命中的行为 api")
    @GetMapping("/trees/referencing")
    public RestResult<List<ActionTreeReferencingVO>> listTreesReferencingActions(
            @RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
            @RequestParam(required = false, name = "actionIds") @Parameter(description = "行为 id（ontology_action.id），可重复传参或逗号分隔") List<Long> actionIds,
            @RequestParam(required = false, name = "actionApis") @Parameter(description = "行为 api，可重复传参或逗号分隔；与 actionIds 合并") List<String> actionApis) {
        return RestResult.ofData(ontologyActionService.listTreesReferencingActions(ontologySpaceId, actionIds, actionApis));
    }


    @Operation(summary = "根据actionApi获取行为详情")
    @GetMapping("")
    public RestResult<OntologyActionDetailVO> getActionByApi(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                                                             @RequestParam(required = true, name = "actionApi") @Parameter(description = "行为api") String actionApi) {
        return RestResult.ofData(ontologyActionService.getActionByApi(ontologySpaceId, actionApi));
    }

    @Operation(summary = "基础函数多对象公共字段：返回各对象共有（apiName 与类型一致、都已关联数据源）的字段，供前端选查询字段/聚合目标/条件字段")
    @PostMapping("/basic-function/common-properties")
    public RestResult<BasicFunctionCommonPropertyVO> basicFunctionCommonProperties(
            @RequestBody @Valid BasicFunctionCommonPropertyParam param) {
        return RestResult.ofData(ontologyActionService.basicFunctionCommonProperties(param));
    }


    @Operation(summary = "执行对象单个行为")
    @PostMapping("/execute")
    public RestResult executeAction(@RequestBody @Valid OntologyActionExecuteParam param) {
        ontologyActionService.executeAction(param);
        return RestResult.success();
    }


    @Operation(summary = "行为测试（真实落库）")
    @PostMapping("/test")
    public RestResult<ActionTestResultVO> testAction(@RequestBody @Valid ActionTestParam param) {
        return RestResult.ofData(ontologyActionService.testAction(param));
    }


    @Operation(summary = "执行行为树（单轮，真实落库）")
    @PostMapping("/tree/execute")
    public RestResult<TreeExecuteResultVO> executeTree(@RequestBody @Valid TreeExecuteParam param) {
        return RestResult.ofData(ontologyActionService.executeTree(param));
    }


    @Operation(summary = "行为树测试（草稿也可试跑，真实落库）")
    @PostMapping("/tree/test")
    public RestResult<TreeExecuteResultVO> testTree(@RequestBody @Valid TreeExecuteParam param) {
        return RestResult.ofData(ontologyActionService.testTree(param));
    }


    @Operation(summary = "批量执行行为树（按对象类型遍历实例，真实落库）")
    @PostMapping("/tree/executeBatch")
    public RestResult<TreeBatchExecuteResultVO> executeTreeBatch(@RequestBody @Valid TreeBatchExecuteParam param) {
        return RestResult.ofData(ontologyActionService.executeTreeBatch(param));
    }


    @Operation(summary = "行为树编辑器目录：节点类型与本空间可绑定行为")
    @GetMapping("/tree/node-defs")
    public RestResult<TreeDefsVO> getTreeDefs(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId) {
        return RestResult.ofData(ontologyActionService.getTreeDefs(ontologySpaceId));
    }


    @Operation(summary = "创建行为调度")
    @PostMapping("/scheduling")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "行为调度创建请求；task 与 rule 按 type 二选一填充",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ActionSchedulingCreateParam.class),
                    examples = {
                            @ExampleObject(name = "rule", summary = "规则调度示例", value = """
                                    {"spaceId":156,"ontologyIdentifier":"abcdef","actionApi":"shipLocation","name":"示例调度","description":"按规则触发","type":"RULE","rule":{"judgeRules":[{"monitorType":"新增","judgeParams":[{"leftOperate":{"type":"dynamic","ontologyId":"abcdef","propertyName":"longitude"},"rightOperate":{"type":"fixed","fixValue":"20.0"},"condition":"GT"}],"actionParam":{"actionApi":"shipLocation"}}]}}"""),
                            @ExampleObject(name = "task", summary = "周期调度示例", value = """
                                    {"spaceId":156,"ontologyIdentifier":"abcdef","actionApi":"shipLocation","name":"示例周期调度","description":"按 cron 周期触发","type":"TASK","task":{"taskCronExpression":"30 * * 1/1 * ? *"}}""")
                    }))
    public RestResult<Long> createScheduling(@RequestBody @Valid ActionSchedulingCreateParam param) {
        var id = ontologyActionService.createScheduling(param);
        return RestResult.ofData(id);
    }

    @Operation(summary = "编辑行为调度")
    @PutMapping("/scheduling")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "行为调度编辑请求；task 与 rule 按 type 二选一填充",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ActionSchedulingUpdateParam.class),
                    examples = {
                            @ExampleObject(name = "rule", summary = "规则调度示例", value = """
                                    {"id":123,"spaceId":156,"ontologyIdentifier":"abcdef","actionApi":"shipLocation","name":"示例调度","description":"按规则触发","type":"RULE","rule":{"judgeRules":[{"monitorType":"新增","judgeParams":[{"leftOperate":{"type":"dynamic","ontologyId":"abcdef","propertyName":"longitude"},"rightOperate":{"type":"fixed","fixValue":"20.0"},"condition":"GT"}],"actionParam":{"actionApi":"shipLocation"}}]}}"""),
                            @ExampleObject(name = "task", summary = "周期调度示例", value = """
                                    {"id":123,"ontologyIdentifier":"abcdef","actionApi":"shipLocation","name":"示例周期调度","description":"按 cron 周期触发","type":"TASK","task":{"taskCronExpression":"30 * * 1/1 * ? *"}}""")
                    }))
    public RestResult updateScheduling(@RequestBody @Valid ActionSchedulingUpdateParam param) {
        ontologyActionService.updateScheduling(param);
        return RestResult.success();
    }


    @Operation(summary = "分页查看行为调度列表")
    @GetMapping("/scheduling/list")
    public RestResult<Page<ActionSchedulingInfoVO>> listScheduling(@RequestParam(required = false, defaultValue = "1") Integer pageNum,
                                                                   @RequestParam(required = false, defaultValue = "10") Integer pageSize,
                                                                   @RequestParam(required = false) @Parameter(description = "调度名称，模糊匹配") String name,
                                                                   @RequestParam(required = false) @Parameter(description = "TASK/RULE，不传查全部") ActionSchedulingTypeEnum type,
                                                                   @RequestParam(required = false) @Parameter(description = "空间 id，按行为所属空间过滤，不传查全部") Integer ontologySpaceId) {

        Page<ActionSchedulingInfoVO> result = ontologyActionService.listScheduling(pageNum, pageSize, name, type, ontologySpaceId);
        return RestResult.ofData(result);
    }


    @Operation(summary = "查询行为调度详情")
    @GetMapping("/scheduling/detail")
    public RestResult<ActionSchedulingDetailVO> getSchedulingDetailById(@RequestParam(required = true, name = "id") @Parameter(description = "id") Long id,
                                                                        @RequestParam(required = true, name = "type") @Parameter(description = "TASK/RULE") ActionSchedulingTypeEnum type) {
        ActionSchedulingDetailVO vo = ontologyActionService.getSchedulingDetailById(id, type);
        return RestResult.ofData(vo);
    }


    @Operation(summary = "删除行为调度")
    @DeleteMapping("/scheduling/{type}/{id}")
    public RestResult deleteScheduling(@PathVariable(name = "type") ActionSchedulingTypeEnum type, @PathVariable(name = "id") Long id) {
        ontologyActionService.removeScheduling(type, id);
        return RestResult.success();
    }


    @Operation(summary = "查询行为执行结果数据，默认10条最新结果")
    @GetMapping("/scheduling/result")
    public RestResult<Page<SchedulingResultVO>> getSchedulingResult(@RequestParam(required = true, name = "id") @Parameter(description = "TASK/RULE 传调度id，MANUAL 传行为id") Long id,
                                                                    @RequestParam(required = true, name = "type") @Parameter(description = "TASK/RULE/MANUAL，手动触发的执行记录查 MANUAL") ActionSchedulingTypeEnum type,
                                                                    @RequestParam(required = false, name = "taskStatus") @Parameter(description = "执行状态过滤，可选") TaskStatusEnum taskStatus,
                                                                    @RequestParam(required = false, name = "beginTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @Parameter(description = "触发时间起，yyyy-MM-dd HH:mm:ss，可选") Date beginTime,
                                                                    @RequestParam(required = false, name = "endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @Parameter(description = "触发时间止，yyyy-MM-dd HH:mm:ss，可选") Date endTime,
                                                                    @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                                                                    @RequestParam(required = false, defaultValue = "10") Integer pageSize) {

        Page<SchedulingResultVO> result = ontologyActionService.getSchedulingResult(id, type, taskStatus, beginTime, endTime, pageNum, pageSize);
        return RestResult.ofData(result);
    }


    @Operation(summary = "按行为分页查询执行日志",
            description = "合并该行为的手动执行记录（MANUAL，按行为id记录）与该行为名下定时、规则调度产生的记录（TASK/RULE，按调度id记录），按记录id倒序。"
                    + "行为树手动执行记录挂在树自身名下，传树 api 查")
    @GetMapping("/log/list")
    public RestResult<Page<ActionExecuteLogVO>> listExecuteLogs(@RequestParam(required = true, name = "ontologySpaceId") @Parameter(description = "对象空间id") Integer ontologySpaceId,
                                                                @RequestParam(required = true, name = "actionApi") @Parameter(description = "行为api") String actionApi,
                                                                @RequestParam(required = false, name = "type") @Parameter(description = "只查某类来源：MANUAL 手动执行 / TASK 定时调度 / RULE 规则调度，不传查全部") ActionSchedulingTypeEnum type,
                                                                @RequestParam(required = false, name = "taskStatus") @Parameter(description = "执行状态过滤，可选") TaskStatusEnum taskStatus,
                                                                @RequestParam(required = false, name = "beginTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @Parameter(description = "触发时间起，yyyy-MM-dd HH:mm:ss，可选") Date beginTime,
                                                                @RequestParam(required = false, name = "endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") @Parameter(description = "触发时间止，yyyy-MM-dd HH:mm:ss，可选") Date endTime,
                                                                @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                                                                @RequestParam(required = false, defaultValue = "10") Integer pageSize) {

        Page<ActionExecuteLogVO> result = ontologyActionService.listExecuteLogs(ontologySpaceId, actionApi, type, taskStatus, beginTime, endTime, pageNum, pageSize);
        return RestResult.ofData(result);
    }


    @Operation(summary = "启动行为调度")
    @PostMapping("/scheduling/start/{type}/{id}")
    public RestResult startScheduling(@PathVariable(name = "type") ActionSchedulingTypeEnum type, @PathVariable(name = "id") Long id) {
        ontologyActionService.startScheduling(type, id);
        return RestResult.success();
    }


    @Operation(summary = "暂停行为调度")
    @PostMapping("/scheduling/stop/{type}/{id}")
    public RestResult stopScheduling(@PathVariable(name = "type") ActionSchedulingTypeEnum type, @PathVariable(name = "id") Long id) {
        ontologyActionService.stopScheduling(type, id);
        return RestResult.success();
    }

}
