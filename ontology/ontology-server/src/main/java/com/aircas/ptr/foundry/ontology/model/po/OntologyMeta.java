package com.aircas.ptr.foundry.ontology.model.po;

import com.aircas.ptr.foundry.common.util.DebeziumDateReader;
import com.aircas.ptr.foundry.ontology.model.enums.OntologySourceEnum;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * ontology_meta
 *
 * @author
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@TableName("ontology_meta")
public class OntologyMeta implements Serializable {
    /**
     * 主键自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 唯一标识
     */
    private String uniqueIdentifier;

    /**
     * 软删除状态位，1有效，0无效
     */
    private Integer status;

    /**
     * 记录创建时间
     */
    @JSONField(deserializeUsing = DebeziumDateReader.class)
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 记录修改时间
     */
    @JSONField(deserializeUsing = DebeziumDateReader.class)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;


    @JSONField(deserializeUsing = DebeziumDateReader.class)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date latestQueryTime;

    /**
     * 图标
     */
    private String icon;

    /**
     * 对象名称
     */
    private String displayName;


    /**
     * 对象描述
     */
    private String description;

    /**
     * 在代码里用的对象名称
     */
    private String apiName;


    private static final long serialVersionUID = 1L;

    /**
     * 分组ids，以“,”隔开
     */
    private String metaGroupId;

    /**
     * 父对象的唯一标识符
     */
    private String parentUniqueIdentifier;

    /**
     * 能否主动生成实体对象
     */
    private Boolean canGenerateEntity;

    /**
     * 对象空间id
     */
    private Integer ontologySpaceId;

    /**
     * 对象分类id
     */
    private Integer ontologyCategoryId;

    /**
     * 对象创建来源，存量对象为空
     */
    private OntologySourceEnum source;

}