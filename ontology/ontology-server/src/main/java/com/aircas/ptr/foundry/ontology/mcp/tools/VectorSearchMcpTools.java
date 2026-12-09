package com.aircas.ptr.foundry.ontology.mcp.tools;

import com.aircas.ptr.foundry.ontology.mcp.McpTools;
import com.aircas.ptr.foundry.ontology.model.param.VectorSearchParam;
import com.aircas.ptr.foundry.ontology.model.vo.GlobalSearchHitVO;
import com.aircas.ptr.foundry.ontology.service.VectorSearchService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 向量全局检索 MCP 工具。
 *
 * <p>与 {@link GlobalSearchMcpTools} 成对：那边是 ES 词面检索，这里是 Milvus 语义召回，
 * 方法委托既有 {@link VectorSearchService}，返回体复用同一个 GlobalSearchHitVO（多带 score）。</p>
 */
@Component
@RequiredArgsConstructor
public class VectorSearchMcpTools implements McpTools {

    private final VectorSearchService vectorSearchService;

    private final ObjectMapper jsonMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Tool(description = """
            向量全局检索：把关键词算成向量，在 Milvus 六类集合里按余弦相似度取最近邻，返回命中项（带 score，余弦，[-1,1]，越大越相似）。
            什么时候用：名称写法拿不准、漏字多字、音译变体、近义表述，或 globalSearch（ES 词面检索）捞不到东西时；
            词面明确、只要前缀/包含匹配时用 globalSearch 更准，这里不做词面兜底。
            paramJson 为 JSON 对象字符串，字段：
            - keyword：查询内容，必填，先经 embedding 服务算成向量；
            - searchType：检索类型，可选，取值 1=空间（含主题/子空间） 2=对象 3=关系 4=属性 5=实例 6=行为；
              不传则六类全查，各自取 top size 后按相似度合并排序；传 1-6 之外的值报错（行为是向量库独有的，ES 没有行为索引）；
            - size：每类返回条数上限，可选，缺省 100；
            - minScore：相似度下限（0~1，服务端只收这个区间），可选，缺省不过滤。入库文本只有各类名称一列，短词之间相似度普遍偏高，
              阈值要按实际命中分布调，不要照抄词面检索的经验值。
            示例：{"keyword":"驱逐舰","searchType":2,"size":20,"minScore":0.6}。
            返回命中列表 [{name, type（命中类型中文）, score, spaceId, spaceName, spaceType,
            uniqueIdentifier（命中文档业务 id）, ontologyUniqueIdentifier, ontologyName, desc, objectId, instanceId, propertyId}]，
            不同命中类型只填对应的 id 字段，其余为空；desc 只有空间/对象/属性/行为命中有值，
            行为命中没有 unique_identifier、对外身份就是 api。
            空数组表示该相似度下无命中（或该类集合还没灌数据），不代表出错。
            两个前提：服务端 foundry.integration.milvus.enabled=true 且 milvus.uri、embedding 均已配置，
            且数据已同步进向量库，否则报错（报错文案会点名缺的是哪一项）；
            MCP 调用不带用户身份，可见范围不按绑定空间收敛，返回的是全平台命中。
            """)
    public List<GlobalSearchHitVO> vectorSearch(
            @ToolParam(description = "检索入参 JSON 对象字符串，如 {\"keyword\":\"驱逐舰\",\"searchType\":2,\"size\":20,\"minScore\":0.6}；keyword 必填，其余可选") String paramJson) {
        if (StringUtils.isBlank(paramJson)) {
            throw new IllegalArgumentException("paramJson 不能为空，应为 {\"keyword\":\"...\"} 形式的 JSON 对象字符串");
        }
        VectorSearchParam param;
        try {
            param = jsonMapper.readValue(paramJson, VectorSearchParam.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("paramJson 解析失败，应为合法 JSON 对象：" + e.getMessage());
        }
        if (StringUtils.isBlank(param.getKeyword())) {
            throw new IllegalArgumentException("keyword（查询内容）不能为空");
        }
        if (param.getSearchType() != null && (param.getSearchType() < 1 || param.getSearchType() > 6)) {
            throw new IllegalArgumentException("searchType 取值范围为 1-6（1=空间 2=对象 3=关系 4=属性 5=实例 6=行为），不传则六类全查");
        }
        if (param.getMinScore() != null && (param.getMinScore() < 0f || param.getMinScore() > 1f)) {
            throw new IllegalArgumentException("minScore 取值范围为 0-1（余弦相似度下限）");
        }
        return vectorSearchService.search(param);
    }
}
