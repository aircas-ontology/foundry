package com.aircas.ptr.foundry.ontology.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.SourceConfig;
import co.elastic.clients.elasticsearch.core.search.SourceFilter;
import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyInstanceDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyLinkGroupDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyMetaDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologyPropertyDTO;
import com.aircas.ptr.foundry.ontology.model.dto.elasticsearch.EsOntologySpaceDTO;
import com.aircas.ptr.foundry.ontology.model.param.GlobalSearchParam;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.GlobalSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class GlobalSearchServiceImpl implements GlobalSearchService {

    private static final String TYPE_SPACE = "空间";
    private static final String TYPE_TOPIC = "主题";
    private static final String TYPE_META = "对象";
    private static final String TYPE_PROPERTY = "属性";
    private static final String TYPE_INSTANCE = "实例";
    private static final String TYPE_LINK_GROUP = "关系分组";

    private static final int DEFAULT_SIZE = 100;
    private static final int MAX_SIZE = 1000;

    /** ontology_space.type：0=空间，1=主题 */
    private static final long SPACE_TYPE_TOPIC = 1L;

    private static final List<String> SOURCE_FIELDS = List.of(
            "id", "display_name", "description", "name", "search_text", "type", "space_type",
            "ontology_space_id", "space_id", "pk", "ontology_uid", "ontology_unique_identifier",
            "unique_identifier", "api_name", "ontology_name", "space_name", "space_display_name");

    /** 参与全局检索的索引列表，从各 ES DTO 的 @Document 注解读取 */
    private static final List<String> SEARCH_INDICES = List.of(
            indexNameOf(EsOntologySpaceDTO.class),
            indexNameOf(EsOntologyMetaDTO.class),
            indexNameOf(EsOntologyPropertyDTO.class),
            indexNameOf(EsOntologyInstanceDTO.class),
            indexNameOf(EsOntologyLinkGroupDTO.class));

    /** 请求参数 searchType 取值：1=空间 2=对象 3=关系 4=属性 5=实例 */
    private static final int SEARCH_TYPE_SPACE = 1;
    private static final int SEARCH_TYPE_META = 2;
    private static final int SEARCH_TYPE_LINK_GROUP = 3;
    private static final int SEARCH_TYPE_PROPERTY = 4;
    private static final int SEARCH_TYPE_INSTANCE = 5;

    /** searchType → 检索索引；空间索引同时承载空间与主题（文档 type 0/1），故 1 查出的命中类型可能是「主题」 */
    private static final Map<Integer, String> SEARCH_TYPE_INDEX_MAP = Map.of(
            SEARCH_TYPE_SPACE, indexNameOf(EsOntologySpaceDTO.class),
            SEARCH_TYPE_META, indexNameOf(EsOntologyMetaDTO.class),
            SEARCH_TYPE_LINK_GROUP, indexNameOf(EsOntologyLinkGroupDTO.class),
            SEARCH_TYPE_PROPERTY, indexNameOf(EsOntologyPropertyDTO.class),
            SEARCH_TYPE_INSTANCE, indexNameOf(EsOntologyInstanceDTO.class));

    /** 索引名 → 命中类型常量，用于 toVO 分支 */
    private static final Map<String, String> INDEX_TYPE_MAP = Map.of(
            indexNameOf(EsOntologySpaceDTO.class), TYPE_SPACE,
            indexNameOf(EsOntologyMetaDTO.class), TYPE_META,
            indexNameOf(EsOntologyPropertyDTO.class), TYPE_PROPERTY,
            indexNameOf(EsOntologyInstanceDTO.class), TYPE_INSTANCE,
            indexNameOf(EsOntologyLinkGroupDTO.class), TYPE_LINK_GROUP);

    /** 每个索引参与关键词匹配的字段列表 */
    private static final Map<String, List<String>> INDEX_SEARCH_FIELDS = Map.of(
            indexNameOf(EsOntologySpaceDTO.class),      List.of("api_name", "display_name"),
            indexNameOf(EsOntologyMetaDTO.class),       List.of("api_name", "display_name"),
            indexNameOf(EsOntologyPropertyDTO.class),   List.of("display_name", "api_name"),
            indexNameOf(EsOntologyInstanceDTO.class),   List.of("name"),
            indexNameOf(EsOntologyLinkGroupDTO.class),  List.of("name"));

    /** 各索引用于空间过滤的字段：空间索引本身以文档 _id 作为空间id，其余索引按所属空间id字段 */
    private static final Map<String, String> INDEX_SPACE_FIELD = Map.of(
            indexNameOf(EsOntologySpaceDTO.class),      "_id",
            indexNameOf(EsOntologyMetaDTO.class),       "ontology_space_id",
            indexNameOf(EsOntologyPropertyDTO.class),   "ontology_space_id",
            indexNameOf(EsOntologyInstanceDTO.class),   "space_id",
            indexNameOf(EsOntologyLinkGroupDTO.class),  "ontology_space_id");

    private final ElasticsearchClient elasticsearchClient;
    private final AuthorizationService authorizationService;

    private static String indexNameOf(Class<?> clazz) {
        return clazz.getAnnotation(Document.class).indexName();
    }

    @Override
    public List<GlobalSearchHitVO> search(GlobalSearchParam param) {
        int size = param.getSize() == null || param.getSize() <= 0 ? DEFAULT_SIZE
                : Math.min(param.getSize(), MAX_SIZE);
        List<String> indices = resolveIndices(param.getSearchType());
        String escapedKeyword = escapeQuery(param.getKeyword());
        Map<AuthorizationService.ResourceType, List<Integer>> readableIds =
                new EnumMap<>(AuthorizationService.ResourceType.class);
        Map<String, List<FieldValue>> scopeByIndex = new HashMap<>();
        List<String> searchableIndices = new ArrayList<>();
        for (String index : indices) {
            AuthorizationService.ResourceType resourceType = resourceTypeForIndex(index);
            if (!readableIds.containsKey(resourceType)) {
                readableIds.put(resourceType, authorizationService.readableSpaceIds(resourceType));
            }
            List<Integer> ids = readableIds.get(resourceType);
            if (ids != null && ids.isEmpty()) {
                continue;
            }
            searchableIndices.add(index);
            scopeByIndex.put(index, ids == null ? null
                    : ids.stream().map(id -> FieldValue.of(id.longValue())).toList());
        }
        if (searchableIndices.isEmpty()) {
            return List.of();
        }
        SearchRequest request = SearchRequest.of(b -> b
                .index(searchableIndices)
                .size(size)
                .source(includeSource(SOURCE_FIELDS))
                .query(q -> q.bool(bool -> {
                    searchableIndices.forEach(index -> {
                        List<String> fields = INDEX_SEARCH_FIELDS.get(index);
                        bool.should(sh -> sh.bool(inner -> {
                            inner.must(m -> m.term(t -> t.field("_index").value(index)))
                                    .must(buildPhraseBoostQuery(fields, escapedKeyword));
                            List<FieldValue> scopeIds = scopeByIndex.get(index);
                            if (scopeIds != null) {
                                inner.filter(f -> f.terms(t -> t.field(INDEX_SPACE_FIELD.get(index))
                                        .terms(v -> v.value(scopeIds))));
                            }
                            return inner;
                        }));
                    });
                    return bool;
                })));
        List<Hit<Map>> hits;
        try {
            SearchResponse<Map> response = elasticsearchClient.search(request, Map.class);
            hits = response.hits().hits();
        } catch (IOException e) {
            log.error("全局检索失败, keyword={}", param.getKeyword(), e);
            throw new BusinessException("全局检索失败：" + e.getMessage(), ResultCode.ERROR);
        } catch (Exception e) {
            log.error("全局检索异常, keyword={}, error={}", param.getKeyword(), e.getMessage(), e);
            throw new BusinessException("全局检索异常：" + e.getMessage(), ResultCode.ERROR);
        }

        Set<String> uidNeeded = hits.stream()
                .filter(h -> h.source() != null)
                .filter(h -> isPropertyIndex(h.index()) || isInstanceIndex(h.index()))
                .map(h -> uidOf(h.index(), h.source()))
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        Map<String, MetaRef> metaByUid = uidNeeded.isEmpty() ? Map.of() : findMetaByUid(uidNeeded);

        List<GlobalSearchHitVO> result = new ArrayList<>(hits.size());
        for (Hit<Map> hit : hits) {
            Map<String, Object> src = hit.source();
            if (src == null) {
                continue;
            }
            GlobalSearchHitVO vo = toVO(hit.index(), hit.id(), src, metaByUid);
            if (vo != null) {
                result.add(vo);
            }
        }
        return result;
    }

    /**
     * searchType 为空 → 五类索引全查；否则只查对应索引。
     */
    private static List<String> resolveIndices(Integer searchType) {
        if (searchType == null) {
            return SEARCH_INDICES;
        }
        String index = SEARCH_TYPE_INDEX_MAP.get(searchType);
        if (index == null) {
            throw new BusinessException("不支持的检索类型：" + searchType + "，取值 1-5", ResultCode.PARAM_ERROR);
        }
        return List.of(index);
    }

    private static AuthorizationService.ResourceType resourceTypeForIndex(String index) {
        if (index.equals(indexNameOf(EsOntologySpaceDTO.class))) {
            return AuthorizationService.ResourceType.SPACE;
        }
        if (index.equals(indexNameOf(EsOntologyLinkGroupDTO.class))) {
            return AuthorizationService.ResourceType.RELATION;
        }
        return AuthorizationService.ResourceType.OBJECT;
    }

    private static boolean isPropertyIndex(String index) {
        return index.equals(indexNameOf(EsOntologyPropertyDTO.class));
    }

    private static boolean isInstanceIndex(String index) {
        return index.equals(indexNameOf(EsOntologyInstanceDTO.class));
    }

    private static String uidOf(String index, Map<String, Object> src) {
        Object uid = isPropertyIndex(index)
                ? src.get("ontology_unique_identifier") : src.get("ontology_uid");
        return uid == null ? null : uid.toString();
    }

    private static GlobalSearchHitVO toVO(String index, String hitId, Map<String, Object> src,
                                          Map<String, MetaRef> metaByUid) {
        GlobalSearchHitVO.GlobalSearchHitVOBuilder vo = GlobalSearchHitVO.builder();
        Long docId = longOf(src.get("id")) != null ? longOf(src.get("id")) : longOf(hitId);
        String type = INDEX_TYPE_MAP.get(index);
        if (type == null) {
            return null;
        }
        switch (type) {
            case TYPE_SPACE -> {
                Long spaceType = longOf(src.get("type"));
                vo.name(str(src.get("display_name")))
                        .type(spaceType != null && spaceType == SPACE_TYPE_TOPIC ? TYPE_TOPIC : TYPE_SPACE)
                        .spaceType(spaceType == null ? null : spaceType.intValue())
                        .desc(str(src.get("description")))
                        .spaceId(docId)
                        .spaceName(str(src.get("display_name")))
                        .uniqueIdentifier(str(src.get("unique_identifier")) != null
                                ? str(src.get("unique_identifier")) : str(src.get("api_name")));
            }
            case TYPE_META -> vo.name(str(src.get("display_name")))
                    .type(TYPE_META)
                    .spaceType(intOf(src.get("space_type")))
                    .desc(str(src.get("description")))
                    .spaceId(longOf(src.get("ontology_space_id")))
                    .spaceName(str(src.get("space_name")))
                    .objectId(docId)
                    .uniqueIdentifier(str(src.get("unique_identifier")));
            case TYPE_PROPERTY -> {
                MetaRef ref = metaByUid.get(str(src.get("ontology_unique_identifier")));
                vo.name(str(src.get("display_name")))
                        .type(TYPE_PROPERTY)
                        .spaceType(intOf(src.get("space_type")))
                        .desc(str(src.get("description")))
                        .spaceId(ref == null ? null : ref.spaceId())
                        .objectId(ref == null ? null : ref.metaId())
                        .propertyId(docId)
                        .ontologyName(str(src.get("ontology_name")))
                        .spaceName(str(src.get("space_name")))
                        .uniqueIdentifier(str(src.get("unique_identifier")))
                        .ontologyUniqueIdentifier(str(src.get("ontology_unique_identifier")));
            }
            case TYPE_INSTANCE -> {
                MetaRef ref = metaByUid.get(str(src.get("ontology_uid")));
                vo.name(str(src.get("name")))
                        .type(TYPE_INSTANCE)
                        .spaceType(intOf(src.get("space_type")))
                        .desc(str(src.get("search_text")))
                        .spaceId(longOf(src.get("space_id")))
                        .spaceName(str(src.get("space_display_name")))
                        .objectId(ref == null ? null : ref.metaId())
                        .instanceId(hitId)
                        .ontologyName(str(src.get("ontology_name")))
                        .uniqueIdentifier(str(src.get("ontology_uid")));
            }
            case TYPE_LINK_GROUP -> vo.name(str(src.get("name")))
                    .type(TYPE_LINK_GROUP)
                    .spaceType(intOf(src.get("space_type")))
                    .spaceId(longOf(src.get("ontology_space_id")))
                    .spaceName(str(src.get("space_name")))
                    .uniqueIdentifier(str(src.get("unique_identifier")));
            default -> {
                return null;
            }
        }
        return vo.build();
    }

    private record MetaRef(Long metaId, Long spaceId) {
    }

    private Map<String, MetaRef> findMetaByUid(Set<String> uids) {
        List<FieldValue> values = uids.stream().map(FieldValue::of).toList();
        SearchRequest request = SearchRequest.of(b -> b
                .index(indexNameOf(EsOntologyMetaDTO.class))
                .size(uids.size())
                .source(includeSource(List.of("id", "unique_identifier", "ontology_space_id")))
                .query(q -> q.terms(t -> t.field("unique_identifier").terms(v -> v.value(values)))));
        try {
            SearchResponse<Map> response = elasticsearchClient.search(request, Map.class);
            Map<String, MetaRef> map = new HashMap<>();
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> src = hit.source();
                if (src == null || src.get("unique_identifier") == null) {
                    continue;
                }
                map.put(src.get("unique_identifier").toString(),
                        new MetaRef(longOf(src.get("id")), longOf(src.get("ontology_space_id"))));
            }
            return map;
        } catch (IOException e) {
            log.error("全局检索反查对象失败, uids={}", uids, e);
            return Map.of();
        }
    }

    private static SourceConfig includeSource(List<String> fields) {
        SourceConfig.Builder builder = new SourceConfig.Builder();
        builder.fetch(true);
        builder.filter(new SourceFilter.Builder().includes(fields).build());
        return builder.build();
    }

    private static String str(Object v) {
        return v == null ? null : v.toString();
    }

    private static Long longOf(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer intOf(Object v) {
        Long value = longOf(v);
        return value == null ? null : value.intValue();
    }

    private static String escapeQuery(String keyword) {
        StringBuilder sb = new StringBuilder(keyword.length() + 8);
        for (int i = 0; i < keyword.length(); i++) {
            char c = keyword.charAt(i);
            switch (c) {
                case '+', '-', '=', '&', '|', '>', '<', '!', '(', ')', '{', '}', '[', ']',
                     '^', '"', '~', '*', '?', ':', '\\', '/', '\'' -> sb.append('\\');
                default -> {
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * 构建查询：精确匹配优先，拼音/英文次之
     * - display_name 完全匹配（term）权重最高
     * - display_name 短语匹配（match_phrase）权重次之，确保中文名称排在拼音前面
     * - api_name/name 完全匹配权重再次之
     * - 前缀匹配权重更低
     * - 模糊匹配权重最低
     */
    private Query buildPhraseBoostQuery(List<String> fields, String keyword) {
        return Query.of(q -> q.bool(bool -> {
            // 完全匹配：所有字段
            for (String field : fields) {
                bool.should(s -> s.term(t -> t
                        .field(field + ".keyword")
                        .value(keyword)
                        .boost(10.0f)));
            }
            // 短语匹配：display_name 优先，确保中文名称排在拼音前面
            for (String field : fields) {
                if (field.equals("display_name") || field.equals("name")) {
                    bool.should(s -> s.matchPhrase(mp -> mp
                            .field(field)
                            .query(keyword)
                            .boost(5.0f)));
                }
            }
            // 前缀匹配：权重次之
            for (String field : fields) {
                bool.should(s -> s.prefix(p -> p
                        .field(field + ".keyword")
                        .value(keyword)
                        .boost(3.0f)));
            }
            // 模糊匹配：权重最低
            for (String field : fields) {
                bool.should(s -> s.match(m -> m
                        .field(field)
                        .query(keyword)
                        .boost(1.0f)));
            }
            return bool;
        }));
    }
}
