package com.aircas.ptr.foundry.ontology.model.dto.cdc;

import lombok.Data;

/**
 * 主库 ontology_action 的 Debezium after/before 行。
 * <p>
 * 不复用 {@code OntologyAction} PO：PO 上 ontology_unique_identifier / property_unique_identifier
 * 是 List&lt;String&gt; 且靠 MyBatis 的 StringListCommaTypeHandler 转换，Debezium 送来的是逗号分隔裸串，
 * 直接绑到 List 字段上会解析成一个整串元素；enum 字段同理存在解析风险，故这里一律用 String。
 */
@Data
public class OntologyActionCdcDTO {

    private Long id;

    private String api;

    private String functionApi;

    /** 挂载对象 unique_identifier，逗号分隔 */
    private String ontologyUniqueIdentifier;

    /** 引用到的属性 unique_identifier，逗号分隔 */
    private String propertyUniqueIdentifier;

    private String displayName;

    private String description;

    /** 行为状态：2 草稿 / 1 已发布 */
    private Integer status;

    /** 行为类别：BASE / APPLICATION / TREE */
    private String actionKind;

    private Integer ontologySpaceId;

    private Integer actionCategoryId;

    private String icon;
}
