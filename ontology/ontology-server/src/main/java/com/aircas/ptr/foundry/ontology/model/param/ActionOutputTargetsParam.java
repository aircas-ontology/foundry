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
 * 按出参绑定指定的写回位置，按维度分两种写法：
 * <ul>
 *   <li>JSON 对象：所有组共用的一份写回位置（出参 key -> 数据位置）；</li>
 *   <li>JSON 数组：一组一份写回位置，GROUP 模式批量测试时按下标与展开后的各组配对，
 *       组数必须与展开后的组数一致；只给一组时等同于一维写法。</li>
 * </ul>
 * <p>每组写回位置内部仍是出参 key -> 单个数据位置，一次执行每个出参只有一个写回位置，
 * 数据位置里不能再写数组。</p>
 */
@Schema(description = "按出参绑定指定的写回位置：JSON 对象是所有组共用的一份；"
        + "JSON 数组是一组一份，GROUP 模式按下标与展开后的各组配对，只给一组等同对象写法")
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonDeserialize(using = ActionOutputTargetsParam.Deserializer.class)
@JsonSerialize(using = ActionOutputTargetsParam.Serializer.class)
// 入站请求体走 Jackson 3、工程内自建 mapper 走 Jackson 2，两个注解各管一侧，缺一不可
@tools.jackson.databind.annotation.JsonDeserialize(using = ActionOutputTargetsParam.Jackson3Deserializer.class)
public class ActionOutputTargetsParam {

    @Schema(name = "values", description = "一份写回位置：出参 key -> {实例主键, 存储分组->行主键}")
    private Map<String, ActionInstanceTargetParam> values;

    @Schema(name = "groups", description = "一组一份写回位置，GROUP 模式按下标与展开后的各组配对")
    private List<Map<String, ActionInstanceTargetParam>> groups;

    public static ActionOutputTargetsParam ofValues(Map<String, ActionInstanceTargetParam> values) {
        return new ActionOutputTargetsParam(values, null);
    }

    public static ActionOutputTargetsParam ofGroups(List<Map<String, ActionInstanceTargetParam>> groups) {
        return new ActionOutputTargetsParam(null, groups);
    }

    /** 一组一份写法的多组形态；只给一组时入口会改写成单份，不再按组配对 */
    @JsonIgnore
    public boolean isGroups() {
        return groups != null;
    }

    @JsonIgnore
    public boolean isEmpty() {
        return groups != null ? groups.isEmpty() : values == null || values.isEmpty();
    }

    /** 本次执行用的一份写回位置：对象写法取 values，数组写法取第一组（多组已在批量配对时逐组落成单份） */
    @JsonIgnore
    public Map<String, ActionInstanceTargetParam> effective() {
        if (groups != null) {
            return groups.isEmpty() ? null : groups.get(0);
        }
        return values;
    }

    /** 对外仍按请求里的形状写回：单份直接是对象，按组给值是一维对象数组 */
    public static class Serializer extends JsonSerializer<ActionOutputTargetsParam> {

        @Override
        public void serialize(ActionOutputTargetsParam value, JsonGenerator gen,
                              SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
                return;
            }
            serializers.defaultSerializeValue(value.isGroups() ? value.getGroups() : value.getValues(), gen);
        }
    }

    public static class Deserializer extends JsonDeserializer<ActionOutputTargetsParam> {

        @Override
        public ActionOutputTargetsParam deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            var node = (JsonNode) p.getCodec().readTree(p);
            if (node == null || node.isNull()) {
                return null;
            }
            if (node.isObject()) {
                return ofValues(readTargets(p, node));
            }
            if (!node.isArray()) {
                throw JsonMappingException.from(p,
                        "outputParams 要写成对象（出参 key -> 写回位置），或对象数组（一组一份写回位置）");
            }
            var groups = new ArrayList<Map<String, ActionInstanceTargetParam>>(node.size());
            for (var item : node) {
                if (item == null || !item.isObject()) {
                    throw JsonMappingException.from(p,
                            "outputParams 按组给值时数组里每个元素都要是一份写回位置对象（出参 key -> 位置）");
                }
                groups.add(readTargets(p, item));
            }
            return ofGroups(groups);
        }
    }

    /** 与上面的 Jackson2 版本同一份口径：入站请求只认 Jackson 3 的 databind 注解 */
    public static class Jackson3Deserializer
            extends tools.jackson.databind.ValueDeserializer<ActionOutputTargetsParam> {

        @Override
        public ActionOutputTargetsParam deserialize(tools.jackson.core.JsonParser p,
                                                    tools.jackson.databind.DeserializationContext ctxt) {
            tools.jackson.databind.JsonNode node = p.readValueAsTree();
            if (node == null || node.isNull()) {
                return null;
            }
            if (node.isObject()) {
                return ofValues(readTargets(ctxt, node));
            }
            if (!node.isArray()) {
                throw tools.jackson.databind.DatabindException.from(p,
                        "outputParams 要写成对象（出参 key -> 写回位置），或对象数组（一组一份写回位置）");
            }
            var groups = new ArrayList<Map<String, ActionInstanceTargetParam>>(node.size());
            for (var item : node) {
                if (item == null || !item.isObject()) {
                    throw tools.jackson.databind.DatabindException.from(p,
                            "outputParams 按组给值时数组里每个元素都要是一份写回位置对象（出参 key -> 位置）");
                }
                groups.add(readTargets(ctxt, item));
            }
            return ofGroups(groups);
        }
    }

    private static Map<String, ActionInstanceTargetParam> readTargets(JsonParser p, JsonNode node)
            throws IOException {
        var targets = new LinkedHashMap<String, ActionInstanceTargetParam>(node.size());
        var fields = node.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            targets.put(entry.getKey(), entry.getValue().isNull() ? null
                    : p.getCodec().treeToValue(entry.getValue(), ActionInstanceTargetParam.class));
        }
        return targets;
    }

    private static Map<String, ActionInstanceTargetParam> readTargets(
            tools.jackson.databind.DeserializationContext ctxt, tools.jackson.databind.JsonNode node) {
        var targets = new LinkedHashMap<String, ActionInstanceTargetParam>(node.size());
        for (var entry : node.properties()) {
            targets.put(entry.getKey(), entry.getValue().isNull() ? null
                    : ctxt.readTreeAsValue(entry.getValue(), ActionInstanceTargetParam.class));
        }
        return targets;
    }
}
