package com.aircas.ptr.foundry.ontology.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 对象创建来源：记录对象是从哪个入口创建出来的，落库存枚举名，存量对象为空。
 *
 * <p>经 MCP 工具（大模型）发起的创建、资产构建、数据源构建、导入一律记 {@link #LLM_BUILD}，
 * 不按业务链路细分，来源反映的是「谁发起」。</p>
 */
@Getter
@AllArgsConstructor
public enum OntologySourceEnum {

    MANUAL("手动创建"),
    ASSET_BUILD("资产构建"),
    DATASOURCE_BUILD("数据源构建"),
    LLM_BUILD("大模型构建"),
    IMPORT("导入创建"),
    TOPIC_COPY("主题创建"),
    CANVAS("画布构建"),
    ;

    private final String name;

    public static String nameOf(OntologySourceEnum source) {
        return source == null ? null : source.getName();
    }
}
