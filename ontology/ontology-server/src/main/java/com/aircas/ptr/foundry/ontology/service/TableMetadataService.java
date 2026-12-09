package com.aircas.ptr.foundry.ontology.service;


import com.aircas.ptr.foundry.ontology.model.vo.DatasourceTableVO;
import com.aircas.ptr.foundry.ontology.model.vo.TableColumnDescVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;


public interface TableMetadataService {

    List<TableColumnDescVO> getColumns(Integer spaceId, String datasourceId);

    void dropDataSource(String schemaName, String dataSourceId);

    void dropColumns(String schemaName, String dataSourceId, List<String> columns);

    void createSchema(String schemaName);

    void initSpaceSchema(String schemaName);

    Page<DatasourceTableVO> getTables(Integer spaceId, String keyword, Integer pageNum, Integer pageSize);

    /**
     * schema 下真实存在的表名；schema 不存在时返回空列表。
     */
    List<String> listTableNames(String schemaName);

    /**
     * schema 在数据湖中占用的磁盘字节数；schema 不存在时返回 0。
     */
    long getSchemaSizeBytes(String schemaName);
}
