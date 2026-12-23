package com.aircas.ptr.foundry.ontology.model.po;


import com.aircas.ptr.foundry.common.util.DebeziumDateReader;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;

import static com.aircas.ptr.foundry.common.constant.DateFormat.DATE_FORMAT_DEFAULT;

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "ontology_space")
public class OntologySpace {


    /**
     * 主键自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;


    /**
     * 名称
     */
    private String displayName;

    /**
     * 图标
     */
    private String icon;

    /**
     * apiName
     */
    private String apiName;


    private String description;

    /**
     * 创建该空间/主题的用户名
     */
    private String username;

    /**
     * 类型：0=空间，1=主题
     */
    private Integer type;

    /**
     * 父空间 ID；普通空间为空，子空间记录创建时选择的源空间 ID。
     */
    private Integer parentSpaceId;


    /**
     * 记录创建时间
     */
    @JsonFormat(pattern = DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    @JSONField(deserializeUsing = DebeziumDateReader.class)
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 记录修改时间
     */
    @JsonFormat(pattern = DATE_FORMAT_DEFAULT, timezone = "GMT+8")
    @JSONField(deserializeUsing = DebeziumDateReader.class)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
