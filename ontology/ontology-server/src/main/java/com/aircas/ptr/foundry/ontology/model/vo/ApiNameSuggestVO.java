package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "apiName 自动生成结果")
public class ApiNameSuggestVO {

    @Schema(name = "apiName", description = "建议的英文 apiName；没有可翻译内容时为空字符串，由用户手动填写", example = "maxFlightAltitude")
    private String apiName;

    @Schema(name = "truncated", description = "是否因超过 63 个字符被截断", example = "false")
    private Boolean truncated;

    @Schema(name = "segments", description = "分词与取词明细，便于用户判断译法")
    private List<SegmentVO> segments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "分词片段")
    public static class SegmentVO {

        @Schema(name = "zh", description = "中文片段", example = "最大")
        private String zh;

        @Schema(name = "en", description = "英文译词；source 为 UNKNOWN 时为空", example = "max")
        private String en;

        @Schema(name = "source", description = "取值来源：TERM=领域术语表，DICT=离线词典，LITERAL=原文英文/数字，UNKNOWN=未识别", example = "TERM")
        private String source;
    }
}
