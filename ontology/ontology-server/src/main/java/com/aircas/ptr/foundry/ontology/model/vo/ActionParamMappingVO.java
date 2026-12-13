package com.aircas.ptr.foundry.ontology.model.vo;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@Schema(description = "行为参数映射VO")
public class ActionParamMappingVO {

    @Schema(description = "关联的函数参数值的spel表达式", example = "data[0].name")
    private String functionParamExpression;

    @Schema(description = "关联的函数参数id；不绑算子的行为为空")
    private Long functionParamId;

    @Schema(description = "参数分类：INPUT 输入参数 / OUTPUT 输出参数；不绑算子的行为为空", example = "INPUT")
    private FunctionParamCategoryEnum category;

    @Schema(description = "函数参数类型文本（集合参数带元素类型，如 List<Double>），与创建页的参数类型同一套写法；"
            + "测试页优先按它展示，不绑算子或对不上函数参数时为空", example = "List<Double>")
    private String paramType;

    @Schema(description = "参数名称")
    private String parameterName;

    @Schema(description = "输入来源：PROPERTY 对象属性 / OBJECT 对象 / LIST List / FIXED 固定值 / EXTERNAL 外部输入")
    private ActionParamSourceEnum sourceType;

    @Schema(description = "输入来源配置（JSON）：固定值存字面量，List 存属性唯一标识数组")
    private String sourceConfig;

    @Schema(description = "对象入参的子字段路径（相对该算子参数，点分层级）；标量参数或整包取值为空", example = "position.longitude")
    private String paramPath;

    @Schema(description = "List 入参按子表行读取的行数；为空按默认 10 行，顺序按行主键倒序", example = "100")
    private Integer rowLimit;

    @Schema(description = "属性关联对象id", required = true, example = "abcd1234")
    private String ontologyUniqueIdentifier;

    @Schema(description = "绑定对象的显示名称：PROPERTY 为该属性所属对象，OBJECT 为对象来源指定的对象；外部输入等不涉及对象时为空",
            example = "舰船轨迹")
    private String ontologyName;

    @Schema(description = "参数对应的对象属性ID", required = true, example = "fdsfa-gfdsagf-dfs")
    private String propertyUniqueIdentifier;

    @Schema(description = "参数对应属性的数据类型", example = "String")
    private OntologyDataTypeEnum propertyType;

    @Schema(description = "参数对应属性的显示名称", example = "推力")
    private String displayName;

    @Schema(description = "绑定属性的显示名称（与 displayName 同值，字段名对齐其余接口的 propertyDisplayName，供界面展示绑定关系）",
            example = "推力")
    private String propertyDisplayName;

    @Schema(description = "参数对应属性所在的存储分组（main 表示主表，其余为子表分组名）；"
            + "按行取参/写回时 dataPrimaryKeys 的分组名就用它，与执行侧同源实时取自对象属性定义，属性换分组后这里跟着变",
            example = "weapon_load")
    private String storageGroup;

    @Schema(description = "出参行输出方式：RESULT_ONLY 仅返回 / WRITE_PROPERTY 写入对象属性；入参行为空")
    private ActionOutputModeEnum outputMode;

    @Schema(description = "参数行的分组号（0 起，编辑页第 N+1 组）：入参、出参行都可带；保存时没传为空，按单组展示", example = "0")
    private Integer groupIndex;

}
