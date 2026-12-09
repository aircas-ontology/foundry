package com.aircas.ptr.foundry.topic.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UploadFileOverviewTypeEnum {

    FILE_TOTAL(0, "文件总数"),
    EXTRACTING(1, "抽取中"),
    FINISHED(2, "抽取完成"),
    FAILED(3, "抽取失败"),
    TARGET(4, "关联目标");

    private final int code;
    private final String label;
}
