package com.aircas.ptr.foundry.ontology.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * apiName 所属的业务类型，决定查重的作用域。
 */
@Getter
@AllArgsConstructor
public enum ApiNameKindEnum {

    /** 对象空间：按 username 区分 */
    SPACE("对象空间"),
    /** 对象：空间内唯一 */
    META("对象"),
    /** 属性：对象内唯一 */
    PROPERTY("属性"),
    /** 关系：空间内查重 */
    LINK_GROUP("关系"),
    /** 函数：空间内唯一 */
    FUNCTION("函数"),
    /** 行为：空间内唯一 */
    ACTION("行为");

    private final String name;
}
