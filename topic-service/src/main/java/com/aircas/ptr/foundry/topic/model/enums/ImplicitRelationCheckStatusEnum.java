package com.aircas.ptr.foundry.topic.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ImplicitRelationCheckStatusEnum {

    PENDING(0, "待校验"),
    SAVED(1, "已保存"),
    IGNORED(2, "已忽略");

    private final int code;
    private final String label;
}
