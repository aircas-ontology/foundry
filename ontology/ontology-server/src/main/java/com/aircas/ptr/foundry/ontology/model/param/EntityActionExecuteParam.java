package com.aircas.ptr.foundry.ontology.model.param;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Schema(description = "实体行为执行请求")
public class EntityActionExecuteParam extends EntityQueryParam {

    @Schema(name = "ontologySpaceId", description = "对象空间id", example = "156")
    @NotNull(message = "ontologySpaceId is null")
    private Integer ontologySpaceId;

    @Schema(name = "actionApi", description = "actionApi", example = "compute")
    @NotBlank(message = "actionApi is null")
    private String actionApi;

    @Schema(name = "dataPrimaryKey",
            description = "存储分组行的数据主键；属性值行为的修改/删除需要它定位到具体一行，"
                    + "main 分组可不传（等同实体主键），绑算子的行为忽略该字段", example = "123")
    private Object dataPrimaryKey;

    @Schema(name = "entityPrimaryKeys", description = "各对象选中的实例主键：对象id -> 实例主键；"
            + "应用行为的入参/出参可能跨对象，映射涉及的对象都要提供；单对象行为可继续只传 entityPrimaryKey")
    private Map<String, Object> entityPrimaryKeys;

    /**
     * 入参方向按对象给的数据位置：对象id -> {实例主键, 存储分组 -> 行主键}。
     * <p>只有内部调用会填（单行为测试把行为树的树级/节点级默认行主键按对象传进来），
     * 对外执行请求不接受，进来时在 {@code EntityServiceImpl#executeAction} 被剥掉。</p>
     */
    @Schema(hidden = true)
    private Map<String, ActionInstanceTargetParam> inputEntities;

    /** 出参方向按对象给的数据位置，同 {@link #inputEntities}，对外执行请求不接受 */
    @Schema(hidden = true)
    private Map<String, ActionInstanceTargetParam> outputEntities;

    @Schema(name = "inputParams", description = "按算子入参指定的数据位置：入参名 -> {实例主键, 存储分组->行主键}。"
            + "同一对象的两个属性入参要读不同实例时用它；命中时优先于 entityPrimaryKeys，"
            + "只影响该入参的读取，不影响出参写回和关系落库；绑定落在关系端点对象上也按这里的实例读，"
            + "关系边仍由 from/to 决定；不绑算子的行为不支持")
    private Map<String, ActionInstanceTargetParam> inputParams;

    /**
     * LIST 入参按元素给的数据位置：入参名 -> 列表元素位置，一个元素一组 {对象, 实例, 分组行}。
     * <p>同一份列表的元素可以来自不同对象、不同实例，所以不能压成一个 {@link #inputParams} 位置；
     * 只有单行为测试的 LIST 入参走这里，内部调用填写，对外执行请求不接受。</p>
     */
    @Schema(hidden = true)
    private Map<String, List<ActionInstanceTargetParam>> inputElementParams;

    /**
     * LIST 入参按子级字段给的数据位置：入参名 -&gt; 属性唯一标识 -&gt; 位置。
     * <p>同一份列表的各子级可以来自不同对象、不同实例，各读各的：给了分组行按行取，
     * 没给行按该子级所在子表的默认行数读，行数不一致按最短的对齐。只有单行为测试的子级定位会填，
     * 内部调用填写，对外执行请求不接受。</p>
     */
    @Schema(hidden = true)
    private Map<String, Map<String, ActionInstanceTargetParam>> inputFieldParams;

    @Schema(name = "outputParams", description = "按出参绑定指定的写回位置：key -> {实例主键, 存储分组->行主键}。"
            + "key 从高到低认属性唯一标识 > 该条绑定的出参字段名 > 该条绑定所属的顶层算子出参名；"
            + "同一算子出参的几个属性写到不同实例时按字段名或属性唯一标识逐条点名；"
            + "命中时优先于 entityPrimaryKeys，只影响该行写回；写回目标是关系对端对象时同样按这里点名的实例落库，"
            + "不被 from/to 遍历覆盖；不绑算子的行为不支持")
    private Map<String, ActionInstanceTargetParam> outputParams;

    /**
     * 按行为定义的出参分组给的写回位置：数组下标 = 出参绑定行的 groupIndex（第 N+1 组），每个元素是一份 key -&gt; 位置。
     * <p>非空时 {@link #outputParams} 不再参与出参定位：每条写属性出参绑定行只在自己那组的 map 里按 key 定位，
     * 组数不超过定义里的出参组数，某条行所在组没给 map 时该行退回对象级实例选择。
     * 由行为测试的 outputParams 数组写法填，对外执行请求仍只认对象写法。</p>
     */
    @Schema(hidden = true)
    private List<Map<String, ActionInstanceTargetParam>> outputParamGroups;

    @Schema(name = "linkedOntologyUniqueIdentifier", description = "关联对象id", example = "123")
    private String linkedOntologyUniqueIdentifier;

    @Schema(name = "linkedEntityPrimaryKey", description = "关联对象id下某实体主键值", example = "123")
    private Object linkedEntityPrimaryKey;

    /**
     * 子表读取规则：顶层入参名 -&gt; 对象id -&gt; 存储分组 -&gt; 规则。
     * <p>请求体里键写成子级字段（父参数名.字段路径），对象与分组由该字段所在的绑定行决定；
     * 只有对象模式的行为测试会填，对外执行请求不接受。</p>
     */
    @Schema(hidden = true)
    private Map<String, Map<String, Map<String, ActionTestListReadRuleParam>>> listReadRules;
}
