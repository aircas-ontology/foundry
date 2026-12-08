package com.aircas.ptr.foundry.ontology.model.po;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Builder
@Accessors(chain = true)
public class TableDesc implements Serializable {

    private String tableName;

    private String description;

    /** 建表用：true 表示主键列已包含在列清单里，不再自带 {@code id SERIAL PRIMARY KEY}。 */
    private Boolean hasPrimaryKey;

}