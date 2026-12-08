package com.aircas.ptr.foundry.ontology.model.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 既是建表入参也是查询列元数据的返回类型：无默认构造器时 MyBatis 会退化成按结果集列序匹配构造器，
 * 列数与字段数一不等就直接报错，故显式保留无参构造器走属性映射。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class TableColumnDesc implements Serializable {

    private String columnName;

    private String description;

    private String type;

    private Boolean isPrimaryKey;

    /** 仅建表用：主键为整型时发 serial，让 {@link #type} 仍能对外报 int4/int8。 */
    private Boolean autoIncrement;

    /** 仅建表用：主键无自增能力时由数据库补值的默认表达式，如 {@code gen_random_uuid()}。 */
    private String defaultValue;
}