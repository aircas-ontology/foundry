package com.aircas.ptr.foundry.ontology.model.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_permission")
@Schema(description = "权限定义")
public class SysPermission {

    @TableId(type = IdType.AUTO)
    @Schema(description = "权限 ID")
    private Long id;

    @Schema(description = "权限编码，如 OBJECT_READ")
    private String permissionCode;

    @Schema(description = "权限名称")
    private String permissionName;

    @Schema(description = "资源类型：SPACE/OBJECT/RELATION/FUNCTION/ACTION/SCHEDULE")
    private String resourceType;

    @Schema(description = "操作类型：READ/WRITE")
    private String operation;

    @Schema(description = "互斥分组，同组权限不能同时授予同一角色")
    private String exclusiveGroup;

    @Schema(description = "前置权限编码，逗号分隔")
    private String requiredPermissionCodes;

    @Schema(description = "排序")
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private Date createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private Date updateTime;
}
