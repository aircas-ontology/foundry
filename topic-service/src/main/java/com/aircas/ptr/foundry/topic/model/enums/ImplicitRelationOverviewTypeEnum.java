package com.aircas.ptr.foundry.topic.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ImplicitRelationOverviewTypeEnum {

    FOUND_TASK(0, "发现任务"),
    FOUND_RELATION(1, "发现关系"),
    PENDING(2, "待校验"),
    SAVED(3, "已保存"),
    IGNORED(4, "已忽略");

    private final int code;
    private final String label;
}
