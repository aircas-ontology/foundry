package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.controller.validator.OntologyIdVerify;
import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOperationEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSubjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @author yangj
 */
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "新增/编辑行为请求")
public class ActionCreateOrUpdateParam {

    /**
     * 基础行为（基础函数除外）绑了属性/关系时必填，只建不绑任何内容的空壳草稿可不传；应用行为可不传。
     * 行为树不指向对象类型，这里为空。因此不能再用基类的 @NotBlank，否则树请求进不了共用入口。
     * 基础函数行为也不传：它作用的对象写在 {@link #basicFunction} 里，可以一次选多个。
     */
    @OntologyIdVerify
    @Schema(name = "ontologyIdentifier", description = "对象id，即行为的操作范围；基础行为（基础函数除外）绑了属性/关系时必填，只建空壳草稿可不传；应用行为可不传；行为树不传", example = "abcdef")
    private String ontologyIdentifier;

    @Schema(name = "ontologySpaceId", description = "所属对象空间id", example = "1", required = true)
    @NotNull(message = "ontologySpaceId is null")
    @SpaceIdVerify
    private Integer ontologySpaceId;

    @Schema(name = "icon", description = "图片url", example = "http://192.168.9.11/aa.jpeg", required = true)
    private String icon;

    @Schema(description = "api名称", example = "satellite", required = true)
    @NotBlank(message = "actionApi is empty")
    private String actionApi;

    @Schema(description = "对象下函数api；应用行为使用（CUSTOMIZE/EXTERNAL/CONTAINER），可不传：不绑算子只能保存为草稿，不能发布；"
            + "属性值、实例关系、基础函数行为不可传", example = "satellite")
    private String functionApi;

    @Schema(description = "行为描述", example = "这是一个行为")
    private String description;

    @Schema(description = "行为显示名称", example = "调用函数")
    @NotBlank(message = "displayName is empty")
    private String displayName;


    @Schema(name = "categoryId", description = "所属行为分类id，对应行为分类体系树的节点id；", example = "1")
    @NotNull(message = "categoryId is null")
    private Integer categoryId;

    @Schema(description = "行为类别：BASE 基础行为 / APPLICATION 应用行为 / TREE 行为树", example = "BASE", required = true)
    @NotNull(message = "actionKind is null")
    private ActionKindEnum actionKind;

    @Schema(description = "基础行为类型：PROPERTY_VALUE 属性值 / LINK 实例关系 / BASIC_FUNCTION 基础函数；actionKind=BASE 时必填。"
            + "BASIC_OPERATOR 基础算子已停止创建和编辑，存量行为仍可读可执行")
    private ActionSubjectTypeEnum subjectType;

    @Schema(description = "基础操作：CREATE 新增 / UPDATE 修改 / DELETE 删除；属性值、实例关系两类必填（只建空壳草稿可不传），基础函数不可传")
    private ActionOperationEnum operation;

    @Schema(description = "目标存储分组（分组名即物理表名，main 主表不允许）；仅行为类型=属性值时必填（只建空壳草稿可不传）")
    private String storageGroup;

    @Schema(description = "已废弃：输出方式已下沉到 mappingIns 每行的 outputMode，应用行为不再需要顶层指定；"
            + "基础函数按配置里有没有结果回写自动给 RESULT_ONLY/WRITE_PROPERTY，不用传；属性值和实例关系行为为空", example = "RESULT_ONLY")
    private ActionOutputModeEnum outputMode;

    @Schema(description = "行为关系映射；应用行为可选填，出参写入对象属性与绑定关系可以并存（绑了关系的同一次执行既回写属性也补关系边）。"
            + "基础行为里实例关系必填（只建空壳草稿可不传）、属性值和基础函数不需要")
    private ActionLinkMappingParam linkMapping;


    @Schema(description = "行为参数列表；基础函数行为不绑算子，不可传")
    private List<ActionParamMappingCreateParam> mappingIns;

    @Schema(description = "基础函数配置（查询的对象、聚合/查询、字段与条件、可选的结果回写）；subjectType=BASIC_FUNCTION 时必填（只建空壳草稿可不传）")
    private ActionBasicFunctionConfig basicFunction;

    @Schema(description = "行为树定义（黑板 + 变量 + 节点树），actionKind=TREE 时必填")
    private BehaviorTreeDefinition treeDefinition;
}
