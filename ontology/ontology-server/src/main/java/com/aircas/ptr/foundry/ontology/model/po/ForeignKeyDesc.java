package com.aircas.ptr.foundry.ontology.model.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 数据湖表上一个单列声明外键。
 * <p>查询返回类型，理由同 {@link TableColumnDesc}：留一个无参构造器，别让 MyBatis 按列序去凑构造器。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class ForeignKeyDesc implements Serializable {

    private String childColumn;

    private String parentTable;

    private String parentColumn;
}
