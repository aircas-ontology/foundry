package com.aircas.ptr.foundry.topic.model.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
     * 文件编号
     */
    private Long fileId;

    /**
     * 同一次确认保存的批次编号
     */
    private String batchId;

    /**
     * 实体属性记录编号
     */
    private Long recordId;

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
     * 属性列表，JSON 文本。按属性分行保存后不再写入。
     */
    private String props;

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
     * 属性值
     */
    private String propertyValue;

    /**
     * 属性分类编号
     */
    private Long categoryId;

    /**
     * 属性元数据，JSON 文本
     */
    private String metadata;

    /**
     * 是否修改：1 已修改，0 未修改。只在确认保存时按属性值是否变化写入。
     */
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer modified;

    /**
     * 开始位置
     */
    @TableField("start_position")
    private Integer start;

    /**
     * 结束位置
     */
    @TableField("end_position")
    private Integer end;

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
