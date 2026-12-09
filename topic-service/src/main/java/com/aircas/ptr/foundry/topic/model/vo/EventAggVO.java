package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.common.constant.DateFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "聚合事件")
public class EventAggVO {

    @Schema(description = "聚合事件编号")
    private Long id;

    @Schema(description = "事件编号")
    private String eventNo;

    @Schema(description = "事件标题")
    private String eventTitle;

    @Schema(description = "事件发生时间", example = "2026-11-24 22:02:00")
    @JsonFormat(pattern = DateFormat.DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    private Date eventTime;

    @Schema(description = "事件状态")
    private String status;

    @Schema(description = "进程描述")
    private String process;

    @Schema(description = "事件位置")
    private String location;

    @Schema(description = "事件经度")
    private Double eventLon;

    @Schema(description = "事件纬度")
    private Double eventLat;

    @Schema(description = "情报来源类型")
    private String sourceType;

    @Schema(description = "情报来源平台")
    private String sourcePlatform;

    @Schema(description = "置信度")
    private String confidence;

    @Schema(description = "事件内容")
    private String eventContent;

    @Schema(description = "关联对象 id，对应 ontology_meta.unique_identifier")
    private String ontologyIdentifier;

    @Schema(description = "对象实例 id，实例主键值，数字主键按字符串存")
    private String instanceId;

    @Schema(description = "对象展示名称，对应 ontology_meta.display_name")
    private String ontologyDisplayName;

    @Schema(description = "关联目标")
    private List<RelatedTargetVO> relatedTargets;
}
