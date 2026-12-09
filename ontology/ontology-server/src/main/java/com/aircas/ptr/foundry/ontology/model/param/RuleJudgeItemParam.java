package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.model.enums.ActionHandleRuleAddConditionEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionRuleConnectType;
import com.aircas.ptr.foundry.ontology.model.enums.RuleMonitorTypeEnum;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.IOException;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "规则判断条件项：先选事件类型（新增/修改/删除），再选对象+属性+输入值做比较判断。"
        + "leftOperate 取对象（可选实例）与属性，condition 是比较符，rightOperate 用固定值；"
        + "新增/删除按事件行的该属性值判断，修改按实例当前属性值判断。"
        + "求值时 AND 优先于 OR，括号可改变优先级；一次 CDC 事件只对应一种事件类型和一个存储分组/对象，"
        + "多个不相关条件之间用 AND 表示同一实例先后发生这些事件（5 分钟累计窗口内凑齐即触发，触发后清空），"
        + "用 OR 表示任一条件成立即触发")
public class RuleJudgeItemParam {

    @Schema(name = "monitorType", description = "事件类型：新增 / 修改 / 删除（兼容旧值 insert/update/delete）。"
            + "事件类型已在规则组 monitorType 上选过时本条可省略；都为空时按属性比较条件（修改语义）处理", example = "新增")
    private RuleMonitorTypeEnum monitorType;

    @Schema(name = "leftOperate", description = "左操作数：选对象+属性（子表属性可选 entityId 限定实例；主表属性不能指定实例）；新增/删除按事件行该属性值判断", required = true)
    private RuleOperateParam leftOperate;

    @Schema(name = "rightOperate", description = "右操作数：新增/删除用 fixed + fixValue 输入比较值；修改可用 fixed，也可用另一个实例属性 dynamic 比较")
    private RuleOperateParam rightOperate;

    @Schema(name = "condition", description = "比较操作符：数字 LT/LE/EQ/NE/GT/GE；字符串 CONTAINS/NOT_CONTAINS/EQ/NE（大小比较仅限数字，不支持 CH）",
            example = "GT")
    private ActionHandleRuleAddConditionEnum condition;

    @Schema(name = "isLeft", description = "本条件前左括号个数，支持嵌套如 (( 传 2；兼容旧布尔传法 true=1/false=0", example = "2")
    // 入站请求体走 Jackson 3、工程内自建 mapper 走 Jackson 2，两个注解各管一侧，缺一不可
    @JsonDeserialize(using = BracketCountDeserializer.class)
    @tools.jackson.databind.annotation.JsonDeserialize(using = Jackson3BracketCountDeserializer.class)
    private Integer isLeft;

    @Schema(name = "isRight", description = "本条件后右括号个数，支持嵌套如 )) 传 2；兼容旧布尔传法 true=1/false=0", example = "2")
    @JsonDeserialize(using = BracketCountDeserializer.class)
    @tools.jackson.databind.annotation.JsonDeserialize(using = Jackson3BracketCountDeserializer.class)
    private Integer isRight;

    @Schema(name = "linkFlag", description = "与下一条的连接符 AND/OR；最后一条不传", example = "AND")
    private ActionRuleConnectType linkFlag;

    /** 括号数量：数字按个数，布尔 true=1/false=0，兼容前端旧传法 */
    public static class BracketCountDeserializer extends JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonToken t = p.currentToken();
            if (t == JsonToken.VALUE_TRUE) {
                return 1;
            }
            if (t == JsonToken.VALUE_FALSE) {
                return 0;
            }
            if (t == JsonToken.VALUE_NUMBER_INT) {
                return p.getIntValue();
            }
            if (t == JsonToken.VALUE_STRING) {
                String s = p.getText().trim();
                if ("true".equalsIgnoreCase(s)) {
                    return 1;
                }
                if ("false".equalsIgnoreCase(s)) {
                    return 0;
                }
                return Integer.valueOf(s);
            }
            return null;
        }
    }

    /** 与上面的 Jackson2 版本同一份口径：入站请求只认 Jackson 3 的 databind 注解 */
    public static class Jackson3BracketCountDeserializer
            extends tools.jackson.databind.ValueDeserializer<Integer> {
        @Override
        public Integer deserialize(tools.jackson.core.JsonParser p,
                                   tools.jackson.databind.DeserializationContext ctxt) {
            var t = p.currentToken();
            if (t == tools.jackson.core.JsonToken.VALUE_TRUE) {
                return 1;
            }
            if (t == tools.jackson.core.JsonToken.VALUE_FALSE) {
                return 0;
            }
            if (t == tools.jackson.core.JsonToken.VALUE_NUMBER_INT) {
                return p.getIntValue();
            }
            if (t == tools.jackson.core.JsonToken.VALUE_STRING) {
                String s = p.getText().trim();
                if ("true".equalsIgnoreCase(s)) {
                    return 1;
                }
                if ("false".equalsIgnoreCase(s)) {
                    return 0;
                }
                return Integer.valueOf(s);
            }
            return null;
        }
    }
}