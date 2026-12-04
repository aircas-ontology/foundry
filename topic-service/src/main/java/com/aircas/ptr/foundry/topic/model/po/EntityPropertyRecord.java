package com.aircas.ptr.foundry.topic.model.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("entity_property_record")
public class EntityPropertyRecord {

    /**
     * 编号，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 文件编号
     */
    private Long fileId;

    /**
     * 实例主键
     */
    private String entityPrimaryKey;

    /**
     * 对象编号
     */
    private String ontologyUniqueIdentifier;

    /**
     * 属性接口名称
     */
    private String propertyApiName;

    /**
     * 属性显示名称
     */
    private String propertyDisplayName;

    /**
     * 属性唯一标识
     */
    private String propertyUniqIdentifier;

    /**
     * 属性值，JSON 文本，如 [8]
     */
    private String propertyValues;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
}
