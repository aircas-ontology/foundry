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
@TableName("implicit_relation_check")
public class ImplicitRelationCheck {

    /**
     * 编号，数据库自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 隐含关系编号
     */
    private Long implicitRelationId;

    /**
     * 对象开始id
     */
    private String ontologyFrom;

    /**
     * 实体开始id
     */
    private String entityPrimaryKeyFrom;

    /**
     * 开始实体名称
     */
    private String displayNameFrom;

    /**
     * 对象结束id
     */
    private String ontologyTo;

    /**
     * 实体结束id
     */
    private String entityPrimaryKeyTo;

    /**
     * 结束实体名称
     */
    private String displayNameTo;

    /**
     * 关系链路，每一层为开始名称和结束名称拼接，多层逗号分割
     */
    private String relationChain;

    /**
     * 对象实例集合，JSON 数组
     */
    private String instanceList;

    /**
     * 对象关系编号，保存时用于更新实体关系
     */
    private String linkUniqIdentifier;

    /**
     * 对象关系的开始对象编号
     */
    private String linkOntologyFrom;

    /**
     * 状态：0待校验，1已保存，2已忽略
     */
    private Integer status;

    /**
     * 是否删除：0未删除，1已删除
     */
    private Integer deleted;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
}
