package com.aircas.ptr.foundry.ontology.repository.datalakeMapper;

import com.aircas.ptr.foundry.ontology.model.po.DatasourceTable;
import com.aircas.ptr.foundry.ontology.model.po.ForeignKeyDesc;
import com.aircas.ptr.foundry.ontology.model.po.TableColumnDesc;
import com.aircas.ptr.foundry.ontology.model.po.TableDesc;
import com.aircas.ptr.foundry.ontology.model.po.TablePrimaryKeyDesc;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TableMetadataMapper {

    List<TableColumnDesc> queryColumnMetadata(@Param("schemaName") String schemaName, @Param("tableName") String tableName);

    List<DatasourceTable> listTables(@Param("schemaName") String schemaName, @Param("keyword") String keyword);

    List<DatasourceTable> listTablesPage(@Param("schemaName") String schemaName,
                                         @Param("keyword") String keyword,
                                         @Param("limit") Integer limit,
                                         @Param("offset") Integer offset);

    Integer countTables(@Param("schemaName") String schemaName, @Param("keyword") String keyword);

    /**
     * schema 在数据湖中占用的磁盘字节数；schema 不存在时返回 0。
     */
    Long querySchemaSizeBytes(@Param("schemaName") String schemaName);

    Boolean isColumnExist(@Param("schemaName") String schemaName,@Param("tableName") String tableName, @Param("columnName") String columnName);


    Boolean isTableExist(@Param("schemaName") String schemaName, @Param("tableName") String tableName);

    /**
     * 表中必须由调用方给值的列（非空且无默认值）。
     * 行为新增属性值时，定义里没绑定的列会写成 null，命中这些列会把行为标记为失效。
     */
    List<String> queryNotNullColumns(@Param("schemaName") String schemaName, @Param("tableName") String tableName);

    Boolean hasAnyRow(@Param("schemaName") String schemaName, @Param("tableName") String tableName);


    String queryPrimaryKeyColumnName(@Param("schemaName") String schemaName, @Param("tableName") String tableName);

    /**
     * 单列主键的生成能力（列名/类型/默认值表达式/identity 标记）。
     * 复合主键、无主键或表不存在返回 null，调用方不做主键兜底。
     */
    TablePrimaryKeyDesc queryTablePrimaryKey(@Param("schemaName") String schemaName, @Param("tableName") String tableName);


    /**
     * 子表上的单列声明外键（复合外键平台不支持，不返回）。
     * 用于手动绑定已有表时探测主子表关联列：第三方同步进来的表，关联列名不受平台 {@code {主表名}_id} 约定。
     */
    List<ForeignKeyDesc> queryForeignKeys(@Param("schemaName") String schemaName, @Param("tableName") String tableName);


    void createTable(@Param("schemaName") String schemaName,@Param("table") TableDesc table, @Param("columns") List<TableColumnDesc> columns);

    void createIndex(@Param("schemaName") String schemaName, @Param("tableName") String tableName,
                     @Param("columnName") String columnName, @Param("indexName") String indexName);

    void addColumns(@Param("schemaName") String schemaName, @Param("tableName") String tableName, @Param("columns") List<TableColumnDesc> columns);

    void dropColumns(@Param("schemaName") String schemaName, @Param("tableName") String tableName, @Param("columns") List<String> columns);

    void dropTable(@Param("schemaName") String schemaName, @Param("tableName") String tableName);

    void createSchema(@Param("schemaName") String schemaName);

    void initSpaceSchema(@Param("schemaName") String schemaName);

}
