package com.aircas.ptr.foundry.ontology.model.param;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 来源为外部输入的参数取值，按维度分两种写法：
 * <ul>
 *   <li>JSON 对象：所有组合共用的一份参数取值（参数名/绑定行字段路径 -> 值）；</li>
 *   <li>JSON 数组：一组一份参数取值，多组时按 inputMode 展开——GROUP 按下标与其它取值轴配对，
 *       CARTESIAN 自由组合。</li>
 * </ul>
 * <p>只给一组时等同于一维写法，不产生取值轴。</p>
 */
@Schema(description = "外部输入参数取值：JSON 对象是共用的一份；JSON 数组是一组一份，多组按 inputMode 展开")
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonDeserialize(using = ActionExternalParamsParam.Deserializer.class)
@JsonSerialize(using = ActionExternalParamsParam.Serializer.class)
// 入站请求体走 Jackson 3、工程内自建 mapper 走 Jackson 2，两个注解各管一侧，缺一不可
@tools.jackson.databind.annotation.JsonDeserialize(using = ActionExternalParamsParam.Jackson3Deserializer.class)
public class ActionExternalParamsParam {

    @Schema(name = "values", description = "一份参数取值：参数名/绑定行字段路径 -> 值")
    private Map<String, Object> values;

    @Schema(name = "groups", description = "一组一份参数取值，多组按 inputMode 展开")
    private List<Map<String, Object>> groups;

    public static ActionExternalParamsParam ofValues(Map<String, Object> values) {
        return new ActionExternalParamsParam(values, null);
    }

    public static ActionExternalParamsParam ofGroups(List<Map<String, Object>> groups) {
        return new ActionExternalParamsParam(null, groups);
    }

    /** 一组一份写法的多组形态；只有一组时入口会改写成单份，不产生取值轴 */
    @JsonIgnore
    public boolean isGroups() {
        return groups != null;
    }

    @JsonIgnore
    public boolean isEmpty() {
        return groups != null ? groups.isEmpty() : values == null || values.isEmpty();
    }

    /** 对外仍按请求里的形状写回：单份直接是对象，按组给值是一维对象数组 */
    public static class Serializer extends JsonSerializer<ActionExternalParamsParam> {

        @Override
        public void serialize(ActionExternalParamsParam value, JsonGenerator gen,
                              SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
                return;
            }
            serializers.defaultSerializeValue(value.isGroups() ? value.getGroups() : value.getValues(), gen);
        }
    }

    public static class Deserializer extends JsonDeserializer<ActionExternalParamsParam> {

        @Override
        public ActionExternalParamsParam deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            var node = (JsonNode) p.getCodec().readTree(p);
            if (node == null || node.isNull()) {
                return null;
            }
            if (node.isObject()) {
                return ofValues(p.getCodec().treeToValue(node, Map.class));
            }
            if (!node.isArray()) {
                throw JsonMappingException.from(p, "params 要写成对象（参数名 -> 值），或对象数组（一组一份参数取值）");
            }
            var groups = new ArrayList<Map<String, Object>>(node.size());
            for (var item : node) {
                if (item == null || !item.isObject()) {
                    throw JsonMappingException.from(p, "params 按组给值时数组里每个元素都要是一份参数对象（参数名 -> 值）");
                }
                groups.add(p.getCodec().treeToValue(item, Map.class));
            }
            return ofGroups(groups);
        }
    }

    /** 与上面的 Jackson2 版本同一份口径：入站请求只认 Jackson 3 的 databind 注解 */
    public static class Jackson3Deserializer
            extends tools.jackson.databind.ValueDeserializer<ActionExternalParamsParam> {

        @Override
        public ActionExternalParamsParam deserialize(tools.jackson.core.JsonParser p,
                                                     tools.jackson.databind.DeserializationContext ctxt) {
            tools.jackson.databind.JsonNode node = p.readValueAsTree();
            if (node == null || node.isNull()) {
                return null;
            }
            if (node.isObject()) {
                return ofValues(ctxt.readTreeAsValue(node, Map.class));
            }
            if (!node.isArray()) {
                throw tools.jackson.databind.DatabindException.from(p,
                        "params 要写成对象（参数名 -> 值），或对象数组（一组一份参数取值）");
            }
            var groups = new ArrayList<Map<String, Object>>(node.size());
            for (var item : node) {
                if (item == null || !item.isObject()) {
                    throw tools.jackson.databind.DatabindException.from(p,
                            "params 按组给值时数组里每个元素都要是一份参数对象（参数名 -> 值）");
                }
                groups.add(ctxt.readTreeAsValue(item, Map.class));
            }
            return ofGroups(groups);
        }
    }
}
