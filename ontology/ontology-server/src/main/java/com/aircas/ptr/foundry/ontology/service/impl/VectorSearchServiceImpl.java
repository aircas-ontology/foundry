package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.param.VectorSearchParam;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.milvus.EmbeddingClient;
import com.aircas.ptr.foundry.ontology.repository.milvus.MilvusVectorClient;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.VectorSearchService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.milvus.v2.service.vector.response.SearchResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 向量全局检索实现：查询词 -> embedding -> 各 collection 取 topK -> 按余弦相似度合并。
 * <p>
 * 可见范围与 ES 侧同规则（有角色绑定空间的用户只能看见其空间 + 本人创建的主题；平台管理员不限），
 * 但主题 id 的取源换成了 Milvus 自己的空间集合，不再回手查 ES——向量检索要能独立降级。
 * <p>
 * 与 ES 有意保持一致的两点：不按 status 过滤（ES 全局检索也没过），
 * 命中文本仍只比对 embed_text 对应的名称/描述语义，不做词面兜底。
 */
@Slf4j
@Service
public class VectorSearchServiceImpl implements VectorSearchService {

    private static final String VECTOR_FIELD = "embedding";
    private static final int DEFAULT_SIZE = 100;
    private static final int MAX_SIZE = 1000;
    /** ontology_space.type：1=主题，0=空间 */
    private static final long SPACE_TYPE_TOPIC = 1L;

    private static final String TYPE_SPACE = "空间";
    private static final String TYPE_TOPIC = "主题";
    private static final String TYPE_META = "对象";
    private static final String TYPE_PROPERTY = "属性";
    private static final String TYPE_INSTANCE = "实例";
    private static final String TYPE_LINK_GROUP = "关系分组";
    private static final String TYPE_ACTION = "行为";

    /** 请求参数 searchType 取值，与 ES 全局检索一致，多出 6=行为 */
    private static final int TYPE_CODE_SPACE = 1;
    private static final int TYPE_CODE_META = 2;
    private static final int TYPE_CODE_LINK = 3;
    private static final int TYPE_CODE_PROPERTY = 4;
    private static final int TYPE_CODE_INSTANCE = 5;
    private static final int TYPE_CODE_ACTION = 6;

    @Value("${foundry.integration.milvus.collection.space:ontology_space_vec}")
    String spaceCollection;
    @Value("${foundry.integration.milvus.collection.meta:ontology_meta_vec}")
    String metaCollection;
    @Value("${foundry.integration.milvus.collection.property:ontology_property_vec}")
    String propertyCollection;
    @Value("${foundry.integration.milvus.collection.link:ontology_link_vec}")
    String linkCollection;
    @Value("${foundry.integration.milvus.collection.action:ontology_action_vec}")
    String actionCollection;
    @Value("${foundry.integration.milvus.collection.instance:ontology_instance_vec}")
    String instanceCollection;

    @Autowired
    MilvusVectorClient milvus;
    @Autowired
    EmbeddingClient embedding;
    @Autowired
    OntologyMetaMapper metaMapper;
    @Autowired
    AuthorizationService authorizationService;

    @Override
    public List<GlobalSearchHitVO> search(VectorSearchParam param) {
        if (!milvus.isEnabled()) {
            throw new BusinessException("向量检索未启用（" + milvus.disabledReason() + "）", ResultCode.PARAM_ERROR);
        }
        if (!embedding.isConfigured()) {
            throw new BusinessException("向量检索不可用：embedding 服务未配置", ResultCode.PARAM_ERROR);
        }
        int size = param.getSize() == null || param.getSize() <= 0
                ? DEFAULT_SIZE : Math.min(param.getSize(), MAX_SIZE);

        List<Float> queryVector;
        try {
            queryVector = embedding.embed(param.getKeyword());
        } catch (Exception e) {
            log.error("向量检索：查询词向量化失败, keyword={}", param.getKeyword(), e);
            throw new BusinessException("向量检索失败：查询词向量化异常 - " + e.getMessage(), ResultCode.ERROR);
        }

        Set<Integer> types = resolveTypes(param.getSearchType());
        String scopeFilter = buildScopeFilter();
        if (scopeFilter == null) {
            return List.of();
        }
        List<GlobalSearchHitVO> merged = new ArrayList<>();
        for (Integer type : types) {
            merged.addAll(searchOne(type, queryVector, scopeFilter, size, param.getMinScore()));
        }
        merged.sort(Comparator.comparing(GlobalSearchHitVO::getScore,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return merged.size() > size ? new ArrayList<>(merged.subList(0, size)) : merged;
    }

    private Set<Integer> resolveTypes(Integer searchType) {
        if (searchType == null) {
            // LinkedHashSet：六类顺序固定，便于同分时结果稳定
            return new LinkedHashSet<>(List.of(TYPE_CODE_SPACE, TYPE_CODE_META, TYPE_CODE_LINK,
                    TYPE_CODE_PROPERTY, TYPE_CODE_INSTANCE, TYPE_CODE_ACTION));
        }
        return Set.of(searchType);
    }

    private List<GlobalSearchHitVO> searchOne(Integer type, List<Float> queryVector, String scopeFilter,
                                              int size, Float minScore) {
        String collection = collectionOf(type);
        List<SearchResp.SearchResult> results;
        try {
            results = milvus.search(collection, VECTOR_FIELD, queryVector, scopeFilter, size, outputFieldsOf(type));
        } catch (Exception e) {
            // 单类集合检索失败不该让整次检索挂掉（例如某个集合还没建 / 还没 load）
            log.warn("向量检索失败, type={}, collection={}, err={}", type, collection, e.getMessage());
            return List.of();
        }
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> entities = results.stream()
                .filter(r -> r != null && r.getEntity() != null)
                .filter(r -> minScore == null || (r.getScore() != null && r.getScore() >= minScore))
                .map(r -> withScore(r.getEntity(), r.getScore()))
                .collect(Collectors.toList());
        if (entities.isEmpty()) {
            return List.of();
        }
        // 属性/实例的 objectId 指向对象主键 id，向量里只存了 uid，回主库补一次
        if (type == TYPE_CODE_INSTANCE) {
            entities = dedupeInstanceRows(entities);
        }
        Map<String, Long> metaIdByUid = type == TYPE_CODE_PROPERTY || type == TYPE_CODE_INSTANCE
                ? findMetaIdsByUid(entities) : Map.of();
        List<GlobalSearchHitVO> vos = new ArrayList<>(entities.size());
        for (Map<String, Object> src : entities) {
            GlobalSearchHitVO vo = toVO(type, src, metaIdByUid);
            if (vo != null) {
                vos.add(vo);
            }
        }
        return vos;
    }

    private String collectionOf(Integer type) {
        return switch (type) {
            case TYPE_CODE_SPACE -> spaceCollection;
            case TYPE_CODE_META -> metaCollection;
            case TYPE_CODE_LINK -> linkCollection;
            case TYPE_CODE_PROPERTY -> propertyCollection;
            case TYPE_CODE_INSTANCE -> instanceCollection;
            case TYPE_CODE_ACTION -> actionCollection;
            default -> throw new BusinessException("不支持的检索类型：" + type + "，取值 1-6", ResultCode.PARAM_ERROR);
        };
    }

    private List<String> outputFieldsOf(Integer type) {
        // 只取回显要用的标量字段，embedding 不取
        List<String> common = List.of("pk", "display_name", "api_name", "description", "space_id", "space_name", "space_type");
        return switch (type) {
            case TYPE_CODE_SPACE -> List.of("pk", "display_name", "api_name", "description", "space_type");
            case TYPE_CODE_META -> common;
            case TYPE_CODE_PROPERTY -> List.of("pk", "display_name", "api_name", "description", "space_id",
                    "space_name", "space_type", "uid", "ontology_uid", "ontology_name");
            case TYPE_CODE_LINK -> List.of("pk", "display_name", "api_name", "space_id", "space_name",
                    "space_type", "uid", "from_name", "to_name", "link_type");
            case TYPE_CODE_ACTION -> List.of("pk", "display_name", "api_name", "description", "space_id",
                    "space_name", "space_type", "uid", "action_kind");
            case TYPE_CODE_INSTANCE -> List.of("pk", "display_name", "api_name", "space_id", "space_name",
                    "space_type", "ontology_uid", "ontology_name", "schema_name", "table_name", "pk_value");
            default -> List.of("pk");
        };
    }

    /**
     * 可见范围：平台管理员返回空串（不限）；其余用户 = 角色绑定的空间 + 其本人创建的主题，
     * 无任何可见空间时返回 null，调用方直接返回空结果。
     * 主题 id 直接查向量侧的空间集合（space_type=1 且 username 命中）。
     */
    private String buildScopeFilter() {
        List<Integer> visibleSpaceIds = authorizationService.visibleSpaceIds();
        if (visibleSpaceIds == null) {
            return "";
        }
        var userContext = UserContextHolder.get();
        List<Long> ids = visibleSpaceIds.stream()
                .filter(Objects::nonNull)
                .map(Integer::longValue)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        String username = userContext == null ? null : userContext.getUsername();
        if (StringUtils.isNotBlank(username) && safeLiteral(username)) {
            try {
                List<Map<String, Object>> topics = milvus.query(spaceCollection,
                        "space_type == " + SPACE_TYPE_TOPIC + " && username == \"" + username + "\"",
                        List.of("pk"), MAX_SIZE);
                for (Map<String, Object> topic : topics) {
                    Long topicId = longOf(topic.get("pk"));
                    if (topicId != null && !ids.contains(topicId)) {
                        ids.add(topicId);
                    }
                }
            } catch (Exception e) {
                // 捞不到主题就只按角色绑定空间过滤，宁可少给结果也不能放开可见范围
                log.warn("向量检索取用户可见主题失败, username={}, err={}", username, e.getMessage());
            }
        }
        if (ids.isEmpty()) {
            return null;
        }
        return "space_id in [" + ids.stream().map(String::valueOf).collect(Collectors.joining(",")) + "]";
    }

    /** 用户名要拼进 Milvus 表达式，含引号或反斜杠时直接放弃主题维度，不给注入留口子 */
    private boolean safeLiteral(String value) {
        if (value.contains("\"") || value.contains("\\")) {
            log.warn("用户名含非法字符，向量检索跳过主题可见范围: {}", value);
            return false;
        }
        return true;
    }

    private Map<String, Long> findMetaIdsByUid(List<Map<String, Object>> entities) {
        Set<String> uids = entities.stream()
                .map(src -> str(src.get("ontology_uid")))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (uids.isEmpty()) {
            return Map.of();
        }
        List<OntologyMeta> metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .select(OntologyMeta::getId, OntologyMeta::getUniqueIdentifier)
                .in(OntologyMeta::getUniqueIdentifier, uids));
        Map<String, Long> map = new HashMap<>();
        for (OntologyMeta meta : metas) {
            map.putIfAbsent(meta.getUniqueIdentifier(), meta.getId());
        }
        return map;
    }

    private GlobalSearchHitVO toVO(Integer type, Map<String, Object> src, Map<String, Long> metaIdByUid) {
        GlobalSearchHitVO.GlobalSearchHitVOBuilder vo = GlobalSearchHitVO.builder()
                .score(floatOf(src.get("_score")))
                .spaceId(longOf(src.get("space_id")));
        switch (type) {
            case TYPE_CODE_SPACE -> {
                Long spaceType = longOf(src.get("space_type"));
                vo.name(str(src.get("display_name")))
                        .type(spaceType != null && spaceType == SPACE_TYPE_TOPIC ? TYPE_TOPIC : TYPE_SPACE)
                        .spaceType(spaceType == null ? null : spaceType.intValue())
                        .desc(str(src.get("description")))
                        // 空间文档的 pk 就是空间 id
                        .spaceId(longOf(src.get("pk")))
                        .spaceName(str(src.get("display_name")))
                        .uniqueIdentifier(str(src.get("api_name")));
            }
            case TYPE_CODE_META -> vo.name(str(src.get("display_name")))
                    .type(TYPE_META)
                    .spaceType(intOf(src.get("space_type")))
                    .desc(str(src.get("description")))
                    .spaceName(str(src.get("space_name")))
                    .objectId(longOf(src.get("pk")))
                    .uniqueIdentifier(str(src.get("uid")));
            case TYPE_CODE_PROPERTY -> vo.name(str(src.get("display_name")))
                    .type(TYPE_PROPERTY)
                    .spaceType(intOf(src.get("space_type")))
                    .desc(str(src.get("description")))
                    .spaceName(str(src.get("space_name")))
                    .propertyId(longOf(src.get("pk")))
                    .uniqueIdentifier(str(src.get("uid")))
                    .ontologyUniqueIdentifier(str(src.get("ontology_uid")))
                    .ontologyName(str(src.get("ontology_name")))
                    .objectId(metaIdByUid.get(str(src.get("ontology_uid"))));
            case TYPE_CODE_LINK -> vo.name(str(src.get("display_name")))
                    .type(TYPE_LINK_GROUP)
                    .spaceType(intOf(src.get("space_type")))
                    .spaceName(str(src.get("space_name")))
                    .uniqueIdentifier(str(src.get("uid")));
            case TYPE_CODE_ACTION -> vo.name(str(src.get("display_name")))
                    .type(TYPE_ACTION)
                    .spaceType(intOf(src.get("space_type")))
                    .desc(str(src.get("description")))
                    .spaceName(str(src.get("space_name")))
                    // 行为没有 unique_identifier，对外身份就是 api
                    .uniqueIdentifier(str(src.get("api_name")))
                    .ontologyUniqueIdentifier(firstUid(str(src.get("uid"))));
            case TYPE_CODE_INSTANCE -> vo.name(str(src.get("display_name")))
                    .type(TYPE_INSTANCE)
                    .spaceType(intOf(src.get("space_type")))
                    .spaceName(str(src.get("space_name")))
                    // 实例向量里没有 search_text（写入侧有意只取实例名），desc 留空
                    .instanceId(str(src.get("pk")))
                    .uniqueIdentifier(str(src.get("ontology_uid")))
                    .ontologyName(str(src.get("ontology_name")))
                    .objectId(metaIdByUid.get(str(src.get("ontology_uid"))));
            default -> {
                return null;
            }
        }
        return vo.build();
    }

    /**
     * 实例向量按 名称 + 物理位置 折叠：同一物理行可被多个对象当主表（pk 里含 ontology_uid），
     * 不折叠就会让重复文档占满 topK。结果已按相似度降序，保留第一条即最相似的那篇。
     */
    private List<Map<String, Object>> dedupeInstanceRows(List<Map<String, Object>> entities) {
        List<Map<String, Object>> kept = new ArrayList<>(entities.size());
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> src : entities) {
            String rowKey = str(src.get("display_name")) + "|" + str(src.get("schema_name"))
                    + "|" + str(src.get("table_name")) + "|" + str(src.get("pk_value"));
            if (seen.add(rowKey)) {
                kept.add(src);
            }
        }
        return kept;
    }

    private Map<String, Object> withScore(Map<String, Object> entity, Float score) {
        Map<String, Object> copy = new HashMap<>(entity);
        copy.put("_score", score);
        return copy;
    }

    private String firstUid(String commaText) {
        if (StringUtils.isBlank(commaText)) {
            return null;
        }
        return commaText.split(",")[0].trim();
    }

    private String str(Object value) {
        return value == null ? null : Objects.toString(value, null);
    }

    private Long longOf(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private Integer intOf(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private Float floatOf(Object value) {
        return value instanceof Number number ? number.floatValue() : null;
    }
}
