package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.document.EntityNode;
import com.aircas.ptr.foundry.ontology.model.dto.ActionContextInfoDTO;
import com.aircas.ptr.foundry.ontology.model.dto.EntityRelationExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyInstancesExportDTO;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import jakarta.validation.Valid;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * @interfaceName: EntityService
 * @author: yangj
 * @date: 2025/4/8 18:26
 * @version: 1.0
 * @description: 实体数据操作，外部接口
 */
public interface EntityService {

    void syncNodes(String ontologyUniqueIdentifier, String schemaName, String datasourceId, String primaryKeyColumnName, String titleKeyColumnName);

    void deleteRelationsByLinkId(String linkId);

    /**
     * 删除一条实例关系：按关系定义与两端实体主键定位边并从图库删除。
     * <p>幂等：边已不存在时直接返回，重复删除不报错。</p>
     */
    void deleteEntityRelation(String linkUniqIdentifier, Object entityPrimaryKeyFrom, Object entityPrimaryKeyTo);

    void deleteNodesAndRelationsByOntologyId(String ontologyUniqueIdentifier);

    /**
     * 删除对象在数据湖中的实例数据：按主键属性绑定的数据源整表清空实体主表及其属性关联分组表。
     * <p>必须在删除属性元数据之前调用，因为定位数据源表依赖主键属性仍在。对象未绑定数据源
     * （无主键属性或缺 datasourceId/schema/列名）时静默跳过，不报错。</p>
     *
     * @param ontologyUniqueIdentifier 对象唯一标识
     */
    void deleteDatalakeInstances(String ontologyUniqueIdentifier);

    List<EntityLinkPropertyVO> getEntityLinksByPrimaryKey(String ontologyUniqueIdentifier, Object entityPrimaryKey);

    /**
     * 查询两个实例之间的所有关联关系（正向边与反向边都返回）。
     *
     * @param fromOntologyUniqueIdentifier 开始对象唯一标识
     * @param fromEntityPrimaryKey         开始实体主键值
     * @param toOntologyUniqueIdentifier   结束对象唯一标识
     * @param toEntityPrimaryKey           结束实体主键值
     * @return 两实例之间的关系边，任一实例无图节点时为空列表
     */
    List<EntityLinkPropertyVO> getEntityLinksBetween(String fromOntologyUniqueIdentifier, Object fromEntityPrimaryKey,
                                                     String toOntologyUniqueIdentifier, Object toEntityPrimaryKey);

    List<EntityPropertyDetailVO> getEntityDetail(String ontologyUniqueIdentifier, Object entityPrimaryKey);

    /**
     * 取实例属性详情，扩展存储分组可按行精确取值。
     *
     * @param rowKeysByGroup 分组名 -> 行主键；指定的分组只取该行（校验行属于本实例），没指定的分组沿用原口径（按主键倒序取最多 10 行）
     */
    List<EntityPropertyDetailVO> getEntityDetail(String ontologyUniqueIdentifier, Object entityPrimaryKey,
                                                 Map<String, Object> rowKeysByGroup);

    /**
     * 取实例属性详情，扩展存储分组可按行精确取值，并可按属性指定读取行数。
     *
     * @param rowKeysByGroup   分组名 -> 行主键；指定的分组只取该行（校验行属于本实例），没指定的分组按主键倒序取
     * @param maxRowsByProperty 属性唯一标识 -> 行数上限；取该分组内绑定属性中最大的行数，没给的属性所在分组按默认 10 行
     */
    List<EntityPropertyDetailVO> getEntityDetail(String ontologyUniqueIdentifier, Object entityPrimaryKey,
                                                 Map<String, Object> rowKeysByGroup,
                                                 Map<String, Integer> maxRowsByProperty);

    Page<EntityInfoVO> getEntities(String ontologyUniqueIdentifier, String propertyName, Object propertyValue, Integer pageNum, Integer pageSize, Boolean needFilterVisibility);

    /**
     * 带关键字模糊搜索的分页查询：keyword 非空时按名称键（无名称键回退主键）模糊匹配，忽略 propertyName/propertyValue。
     */
    Page<EntityInfoVO> getEntities(String ontologyUniqueIdentifier, String propertyName, Object propertyValue, String keyword,
                                   Integer pageNum, Integer pageSize, Boolean needFilterVisibility);

    List<EntityNode> getByByOntologyUniqIdentifier(String ontologyIdentifier);

    String executeAction(EntityActionExecuteParam param) throws Exception;

    void updateProperty(EntityUpdateParam param);

    void createEntityNodes(String ontologyIdentifier);

    List<EntityIdsQueryVO> getByEntityIds(List<EntityIdsQueryParam> params);

    List<EntityLinksVO> getAllLinksByEntityIds(List<EntityIdsQueryParam> param);

    EntityNode findOneByOntologyUniqIdentifier(String ontologyIdentifier);

    void updateEntityPropertyAndRelation(String jsonString, ActionContextInfoDTO actionContext);

    void completeEntityNode(String ontologyUniqueIdentifier, Map<String, Object> entityPropertyMap);

    void deleteEntityNodeAndRelations(String ontologyUniqueIdentifier, Object entityPrimaryKey);

    /**
     * 单行实例数据 -> 图库节点（upsert，按「对象 + 归一化主键」定位已存在节点，仅名称变化时覆盖）。
     *
     * @return true 表示本次新建了节点（图库此前无该实例节点）
     */
    boolean upsertEntityNode(String ontologyUniqueIdentifier, String tableName, Object primaryKeyValue, String displayName);

    /**
     * 批量实例数据 -> 图库节点，语义同 {@link #upsertEntityNode}，用于全量同步按页写入。
     *
     * @param pkToDisplayName 主键值 -> 展示名，同一主键只写一次
     * @return 本次写入（新建 + 改名）的节点数
     */
    int upsertEntityNodes(String ontologyUniqueIdentifier, String tableName, Map<Object, String> pkToDisplayName);

    /**
     * 清理该对象的图库孤儿节点：删除主键不在 {@code keepPrimaryKeyValues} 中的节点及其相邻关系边，
     * 用于全量同步以数据湖当前内容为准收敛图库。主键为空的节点不参与清理。
     *
     * @param keepPrimaryKeyValues 本次同步到的全部主键值
     * @return 实际删除的节点数
     */
    int deleteEntityNodeOrphans(String ontologyUniqueIdentifier, Collection<Object> keepPrimaryKeyValues);

    void generateEntities(EntityGenerateParam param);

    Page<List<EntityPropertyGenericQueryVO>> genericQuery(EntityPropertyGenericQueryParam param);

    /**
     * 跨对象统一聚合：每个对象各取一列（各自的表、关联与条件），UNION ALL 合成一批值后在外层做一次聚合函数。
     *
     * <p>不走 {@link #genericQuery} 逐对象查：那种算法每个对象各得一个值，AVG、COUNT 这类结果没法再拿
     * 各对象的值合并出全局值（三个对象平均 90 不等于两个大对象和一个小对象的平均）。
     * 返回壳与通用查询的聚合一致：普通聚合一条记录一个值，DISTINCT 是去重后的那批值。</p>
     */
    Page<List<EntityPropertyGenericQueryVO>> genericAggregateUnion(EntityUnionAggregateParam param);

    /**
     * 跨对象合并查询：每个对象各查一遍同一批字段，SQL 层 UNION ALL 拼起来后统一分页、统一算总行数。
     *
     * <p>与 {@link #genericQuery} 逐对象查再在内存合并的差别：分页与总数要作用在整批结果上，
     * 各对象各查一页再拼会让页码失去意义。字段按 apiName 共用，各对象按自己的属性表解析。</p>
     */
    Page<List<EntityPropertyGenericQueryVO>> genericQueryUnion(EntityUnionQueryParam param);

    EntityPropertyRowDetailVO getEntityPropertyRowDetail(EntityPropertyRowQueryParam param);

    Page<EntityPropertyRowDetailVO.PropertyGroupData> getEntityPropertyRowDetailPage(EntityPropertyRowPageQueryParam param);

    /**
     * 按对象+存储分组批量取数：每个分组各自的表按指定属性排序取前 limit 条（不传 limit 取全部），
     * 每行带上所属实体在主存储分组里的展示名。
     *
     * <p>传了 entityPrimaryKey 就只取该实例在此分组下的数据行（实体不存在直接报错，与 row_detail 口径一致），
     * 不传则覆盖该对象全部实例的数据。</p>
     *
     * <p>filters 复用通用查询的过滤树（大于/小于/等于/IN/BETWEEN/LIKE 等）与值类型校验；
     * 分组数据都在同一张表里，所以过滤属性只能是本分组的属性。</p>
     */
    List<EntityStorageGroupDataVO> queryByStorageGroup(List<EntityStorageGroupQueryParam> params);

    List<Object> createEntities(EntityCreateParam params);

    void insertEntityProperty(EntityPropertyInsertParam param);

    void updateEntityProperty(EntityPropertyUpdateParam param);

    void deleteEntityProperty(EntityPropertyDeleteParam param);

    /**
     * 写回值按目标属性的数据类型转换，供所有要把值落到属性列的链路复用。
     *
     * <p>查询出来的值和脚本回传的值经常与目标列不同型（字符串写成数值列、时间写成字符串），
     * 原样进 SQL 会被数据库按列类型拒掉，报错点还落在插库那一步。算子出参回写与
     * 基础函数结果回写共用这里，转不动时抛出可读错误而不是留给数据库报错。</p>
     */
    Object convertWriteValue(Object value, OntologyProperty property);

    Integer countEntity(String datasourceSchema, String datasourceId);

    /**
     * 多张实体表的行数合计，供空间统计一次取回实例数量；tableNames 为空时返回 0。
     */
    long countEntities(String datasourceSchema, List<String> tableNames);

    void updateEntityRelation(EntityRelationUpdateParam param);

    /**
     * 导出指定对象的全量实例数据（仅节点）。
     *
     * <p>数据来源为数据湖物理表：以主键属性所在主表全量行为骨架，
     * 按 {@code table_field_mapping} 将关联表属性内存 join 入节点。
     * 若对象未绑定数据源（无实体表），则返回空 nodes。</p>
     *
     * @param ontologyUniqueIdentifier 对象唯一标识
     * @return 实例导出结构，无实体表时 nodes 为空列表
     */
    OntologyInstancesExportDTO exportInstances(String ontologyUniqueIdentifier);

    /**
     * 导入指定对象的实例数据（若导出结构中带有 instances）。
     *
     * <p>将每个导出节点还原为实体行写入数据湖物理表：主键 id 由数据库 SERIAL 重新生成，
     * 丢弃导出携带的原 id；关联表（非 main 存储分组）属性按 List 下标还原为一对多多行。
     * 仅写数据湖，不建 ArangoDB 图节点。对象未绑定数据源或无有效节点时静默跳过。</p>
     *
     * @param ontologyUniqueIdentifier 对象唯一标识
     * @param instances                实例导出结构，为 null 或 nodes 为空时不做任何操作
     * @return 导出主键（字符串归一化）到新主键的映射，供实例关系边重新落位；无实例时为空 map
     */
    Map<String, Object> importInstances(String ontologyUniqueIdentifier, OntologyInstancesExportDTO instances);

    /**
     * 导出指定关系下图库 relation 中状态非 DELETE 的实例关系边。
     *
     * <p>图库里只保留真实成立的关系边，未点亮的实例对没有边，因此导出即所得。
     * 单条关系超过上限时截断并告警。</p>
     *
     * @param linkUniqueIdentifier 关系唯一标识
     * @return 实例关系边列表，端点节点缺失的边会被跳过
     */
    List<EntityRelationExportDTO> exportEntityRelations(String linkUniqueIdentifier);

    /**
     * 按导出的实例关系边精确落位到新建关系上。
     *
     * <p>只写导出文件里的那些实例对（状态与时间窗原样搬运），端点对已存在则覆盖，
     * 不会为未点亮的实例对补边。两端节点需已同步到图库。</p>
     *
     * @param linkUniqueIdentifier 新关系唯一标识
     * @param relations            导出的实例关系边，端点主键为导出时的主键
     * @param fromPkMapping        开始对象「导出主键 → 新主键」映射，来自 importInstances
     * @param toPkMapping          结束对象「导出主键 → 新主键」映射，来自 importInstances
     */
    void importEntityRelations(String linkUniqueIdentifier,
                               List<EntityRelationExportDTO> relations,
                               Map<String, Object> fromPkMapping,
                               Map<String, Object> toPkMapping);

    /**
     * 按对象空间 + 对象查询实例数据的指定属性值，支持可选过滤条件。
     * <p>过滤条件中的属性必须是该对象的属性，值类型需与属性定义的类型兼容，
     * 执行查询前先做完整校验，避免类型不匹配或 SQL 异常。</p>
     *
     * @param param 查询参数，包括 spaceId、ontologyUniqueIdentifier、propertyApiNames 及可选 filters
     * @return 分页结果
     */
    Page<List<EntityPropertyGenericQueryVO>> queryInstancePropertyData(EntityInstanceDataQueryParam param);
}
