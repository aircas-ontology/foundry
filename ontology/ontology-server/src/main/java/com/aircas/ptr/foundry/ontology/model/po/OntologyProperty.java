package com.aircas.ptr.foundry.ontology.model.po;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.util.DebeziumDateReader;
import com.aircas.ptr.foundry.ontology.repository.handler.OntologyDataTypeTolerantTypeHandler;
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
 * ontology_property
 *
 * @author
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "ontology_property", autoResultMap = true)
public class OntologyProperty implements Serializable {
    /**
     * 主键自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;


    /**
     * uniq id
     */
    private String uniqueIdentifier;

    /**
     * 软删除标志位，1有效 0无效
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

    /**
     * 对象id
     */
    private String ontologyUniqueIdentifier;

    /**
     * 数据源的字段名称，即映射
     */
    private String datasourceColumnName;

    /**
     * 属性基础类型、时间、字符、数值
     */
    @TableField(typeHandler = OntologyDataTypeTolerantTypeHandler.class)
    private OntologyDataTypeEnum propertyType;

    /**
     * 属性名称
     */
    private String displayName;

    /**
     * 属性描述
     */
    private String description;


    /**
     * 在代码里用的属性名称、驼峰式
     */
    private String apiName;

    /**
     * 是否为主键，1是0否
     */
    private Integer isPrimaryKey;

    /**
     * 是否为名称键，将该属性作为对象的显示名称，1是0否
     */
    private Integer isTitleKey;


    /**
     * 数据源ID
     */
    private String datasourceId;

    /**
     * 属性在实体中可见性
     */
    private Integer visibility;

    /**
     * 属性默认值
     */
    private String defaultValue;

    /**
     * 属性存储分组
     */
    private String storageGroup;

    /**
     * schema
     */
    private String datasourceSchema;

    /**
     * 数据库
     */
    private String datasourceDb;


    /**
     * 属性分类id
     */
    private Integer propertyCategoryId;


    /**
     * 属性元数据，字符串原样存储（约定为JSON对象字符串），业务逻辑自行解析
     */
    private String metadata;


    private static final long serialVersionUID = 1L;

}