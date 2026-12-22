package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Schema(description = "可管理空间信息")
public class PermissionSpaceVO {

    @Schema(description = "空间 ID")
    private Integer spaceId;

    @Schema(description = "空间显示名称")
    private String displayName;

    @Schema(description = "空间 apiName")
    private String apiName;

    @Schema(description = "空间描述")
    private String description;

    @Schema(description = "空间图标 URL")
    private String iconUrl;

    @Schema(description = "空间类型")
    private Integer type;

    @Schema(description = "创建人用户名")
    private String creatorUsername;

    @Schema(description = "空间管理员用户 ID 列表")
    private List<Integer> ownerUserIds;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
