package com.aircas.ptr.foundry.topic.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ExtractProgressEnum {

    NOT_STARTED(0, "未抽取"),
    EXTRACTING(1, "抽取中"),
    FINISHED(2, "抽取完成"),
    FAILED(3, "抽取失败");

    private final int code;
    private final String label;
}
