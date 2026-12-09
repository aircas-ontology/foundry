package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.common.constant.DateFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@Schema(description = "文件总览统计汇总")
public class UploadFileOverviewStatVO {

    @Schema(description = "类型：0文件总数，1抽取中，2抽取完成，3抽取失败，4关联目标")
    private String type;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "进度，仅抽取中、抽取完成、抽取失败返回，为该数量占文件总数的比例")
    private BigDecimal progress;

    @Schema(description = "创建人")
    private String creator;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date createTime;
}
