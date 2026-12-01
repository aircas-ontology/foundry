package com.aircas.ptr.foundry.ontology.service;


import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.dto.ActionContextInfoDTO;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.TaskStatusEnum;
import com.aircas.ptr.foundry.ontology.model.param.ActionCreateOrUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.BasicFunctionCommonPropertyParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionSchedulingUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.EntityActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionTestParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyActionExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.TreeBatchExecuteParam;
import com.aircas.ptr.foundry.ontology.model.param.TreeExecuteParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.Date;
import java.util.List;

public interface OntologyActionService extends IService<OntologyAction> {

    void removeByOntologyIdentifier(String ontologyIdentifier);

    void createAction(ActionCreateOrUpdateParam param);

    void updateAction(ActionCreateOrUpdateParam param);

    /**
     * 发布行为：草稿的行为置为已发布，才对智能体和调度可用。
     * 应用行为允许建不绑算子/对象/属性/关系的空壳草稿，基础行为允许建不绑对象/属性/关系的空壳草稿，这类行为不能发布。
     * 绑算子的行为要求算子已发布，否则执行时取不到可用版本。
     * <p>行为树走同一个接口：树没有版本，状态就是唯一开关，发布前会用库里的树定义重新校验一次。</p>
     *
     * @param ontologySpaceId 对象空间id
     * @param actionApi       行为 api，行为 api 只在空间内唯一，发布必须带空间定位
     */
    void publishAction(Integer ontologySpaceId, String actionApi);

    /**
     * 撤回发布：已发布的行为退回草稿状态，行为树的下线同样走这里。
     * <p>被行为树引用的行为不能撤回；树的下线要同时失效编译缓存，否则缓存里的旧树仍会被执行。</p>
     *
     * @param ontologySpaceId 对象空间id
     * @param actionApi       行为 api
     */
    void unpublishAction(Integer ontologySpaceId, String actionApi);

    void deleteActionByApi(Integer ontologySpaceId, String actionApi);

    /**
     * 分页查行为/行为树列表。
     *
     * @param actionKinds 行为类别，多选；不传查全部类别
     */
    Page<OntologyActionInfoVO> pageGetActionByOntologyId(Integer ontologySpaceId, String ontologyId, Integer categoryId,
                                                         String keyword, Integer status, List<ActionKindEnum> actionKinds,
                                                         Integer pageNum, Integer pageSize);

    /**
     * 主题新建时可选的已发布行为。
     * <p>按属性、关系、对象、函数四个维度收窄：挂载对象与传入对象有交集，行为引用到传入属性之一，
     * 行为绑定到传入关系之一，应用行为的算子 api 落在传入函数里；同时传的维度取交集。
     * 四个维度至少传一个，对象不再必传。同一个行为被多个维度命中时只返回一条。</p>
     *
     * @param ontologySpaceId      对象空间 id
     * @param ontologyIdentifiers  对象编号（对象 uniqueIdentifier），可逗号分隔或重复传参
     * @param functionApis         函数编号（函数 api），可逗号分隔或重复传参
     * @param propertyIdentifiers  属性编号（属性 uniqueIdentifier），可逗号分隔或重复传参
     * @param linkIdentifiers      关系编号（关系 uniqueIdentifier），可逗号分隔或重复传参
     */
    List<OntologyActionInfoVO> listSelectableActions(Integer ontologySpaceId, List<String> ontologyIdentifiers,
                                                     List<String> functionApis, List<String> propertyIdentifiers,
                                                     List<String> linkIdentifiers);

    /**
     * 反查引用了给定行为的行为树：主题创建时前端选完行为，用它的结果带出依赖这些行为的树。
     * <p>行为按 id 或 api 定位，两者合并；树节点按行为 api 引用，命中任一即返回，并回传命中的行为 api。</p>
     *
     * @param ontologySpaceId 对象空间id
     * @param actionIds       行为 id（ontology_action.id），可逗号分隔或重复传参
     * @param actionApis      行为 api，可逗号分隔或重复传参
     */
    List<ActionTreeReferencingVO> listTreesReferencingActions(Integer ontologySpaceId, List<Long> actionIds,
                                                              List<String> actionApis);

    OntologyActionDetailVO getActionByApi(Integer ontologySpaceId, String actionApi);

    /**
     * 基础函数多对象的公共字段：前端选了多个对象后，查询字段、聚合目标与条件字段只能从这批里选。
     * <p>只返回每个对象都有、类型完全一致且都已关联数据源的属性；单对象时返回该对象全部可用字段。</p>
     */
    BasicFunctionCommonPropertyVO basicFunctionCommonProperties(BasicFunctionCommonPropertyParam param);

    /**
     * 按对象下全部实例执行行为（对外手动触发）：一次请求记一条手动执行日志。
     */
    String executeAction(OntologyActionExecuteParam param);

    /**
     * 调度链路的执行入口：定时任务按对象下全部实例遍历执行走这里，
     * 执行日志由调度侧按 TASK 记录，这里不再记手动执行日志。
     */
    String executeActionForScheduling(OntologyActionExecuteParam param);

    /**
     * 执行不绑算子的基础行为（属性值 / 实例关系）：按行为定义对单个实体真实落库。
     * 行为测试与实例执行共用这套执行体，调用方需带齐该行为定位数据所需的键
     * （属性值行为的分组数据主键、实例关系行为的对端实体主键）。
     *
     * @param param    单实体执行入参
     * @param infoDTO  已初始化的行为上下文，取其中的行为定义与外部输入参数
     * @return 本次落库动作说明
     */
    String executeBaseAction(EntityActionExecuteParam param, ActionContextInfoDTO infoDTO);

    /**
     * 行为测试：用一条真实实例数据把行为跑通并落库，用于发布前验证定义是否可用。
     * <p>对外手动触发入口，一次测试请求记一条手动执行日志（批量展开的各组也算这一次）。</p>
     *
     * @param param 行为 api + 本端/对端实体主键 + 外部输入参数取值
     * @return 本次落库动作说明；绑算子的行为附带算子返回结果
     */
    ActionTestResultVO testAction(ActionTestParam param);

    /**
     * 调度链路的测试执行入口：定时任务存的实体执行参数与规则调度命中后的执行都走这里，
     * 执行日志由调度侧按 TASK/RULE 记录，这里不再记手动执行日志。
     *
     * @param param 行为 api + 本端/对端实体主键 + 外部输入参数取值
     * @return 本次落库动作说明；绑算子的行为附带算子返回结果
     */
    ActionTestResultVO testActionForScheduling(ActionTestParam param);

    /**
     * 行为树执行：一次树执行只针对一条实例数据，全树共用它，节点跑通即真实落库。
     * <p>
     * 单轮求值，不产生 RUNNING；循环、冷却、限时、并行都在单次请求内生效。
     * <p>
     * 一次请求记一条手动执行日志；行为树还没接调度，若后续要接，日志记录要挪到对外入口，不能留在执行体里。
     *
     * @param param 树 api + 全树默认实例/数据位置 + 行为外部入参，可按节点用 nodeExecutes 覆盖
     * @return 整树状态 + 结束时黑板快照 + 逐节点结果
     */
    TreeExecuteResultVO executeTree(TreeExecuteParam param);

    /**
     * 行为树测试：草稿树也可以试跑，用于发布前验证编排；与正式执行一样真实落库。
     *
     * @param param 树 api + 全树默认实例/数据位置 + 行为外部入参，可按节点用 nodeExecutes 覆盖
     * @return 整树状态 + 结束时黑板快照 + 逐节点结果
     */
    TreeExecuteResultVO testTree(TreeExecuteParam param);

    /**
     * 批量执行行为树：按对象类型遍历实例数据，每条实例独立跑一遍整棵树。
     * <p>单条实例失败不中断整批；明细默认只返回失败实例，需要成功明细时由 includeSuccess 打开。</p>
     *
     * @param param 树 api + 要遍历的对象类型 + 分片参数 + 共用的执行入参
     * @return 本次执行的实例数、成功失败计数与失败明细
     */
    TreeBatchExecuteResultVO executeTreeBatch(TreeBatchExecuteParam param);

    /**
     * 行为树编辑器目录：节点类型清单 + 本空间内可作为行为节点绑定的已发布行为。
     *
     * @param ontologySpaceId 对象空间id，可绑定行为只取该空间
     */
    TreeDefsVO getTreeDefs(Integer ontologySpaceId);

    Long createScheduling(ActionSchedulingCreateParam param);

    void updateScheduling(ActionSchedulingUpdateParam param);

    void removeScheduling(ActionSchedulingTypeEnum type, Long id);

    void startScheduling(ActionSchedulingTypeEnum type, Long id);

    void stopScheduling(ActionSchedulingTypeEnum type, Long id);

    ActionSchedulingDetailVO getSchedulingDetailById(Long id, ActionSchedulingTypeEnum type);

    Page<ActionSchedulingInfoVO> listScheduling(Integer pageNum, Integer pageSize, String name, ActionSchedulingTypeEnum type, Integer ontologySpaceId);

    Page<SchedulingResultVO> getSchedulingResult(Long id, ActionSchedulingTypeEnum type, TaskStatusEnum taskStatus,
                                                 Date beginTime, Date endTime, Integer pageNum, Integer pageSize);

    /**
     * 按行为分页查询执行日志：手动执行（按行为id记录）+ 该行为名下定时、规则调度产生的记录（按调度id记录）合并后按记录id倒序。
     *
     * @param ontologySpaceId 对象空间id，行为在该空间内按 api 唯一定位
     * @param actionApi       行为api
     * @param type            只查某类来源时可传 MANUAL/TASK/RULE，不传查全部
     * @param taskStatus      执行状态过滤，可选
     * @param beginTime       触发时间起，可选
     * @param endTime         触发时间止，可选
     */
    Page<ActionExecuteLogVO> listExecuteLogs(Integer ontologySpaceId, String actionApi, ActionSchedulingTypeEnum type,
                                             TaskStatusEnum taskStatus, Date beginTime, Date endTime,
                                             Integer pageNum, Integer pageSize);
}
