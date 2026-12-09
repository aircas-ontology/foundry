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
@TableName("entity_property_history")
public class EntityUpdateProperty {

    /**
     * 编号，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 数据主键
     */
    private String dataPrimaryKey;

    /**
     * 实体主键
     */
    private String entityPrimaryKey;

    /**
     * 属性存储分组
     */
    private String storageGroup;

    /**
     * 对象编号
     */
    private String ontologyIdentifier;

    /**
     * 属性列表，JSON 文本
     */
    private String props;

    /**
     * 是否更新成功：0失败，1成功
     */
    private Integer success;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
}
