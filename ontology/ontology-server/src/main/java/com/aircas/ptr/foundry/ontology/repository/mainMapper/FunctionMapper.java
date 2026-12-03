package com.aircas.ptr.foundry.ontology.repository.mainMapper;

import com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FunctionMapper extends BaseMapper<Function> {

    /**
     * 版本分组分页：按 api 分组，每组仅取版本号最大的一条记录
     *
     * @param page            分页参数
     * @param ontologySpaceId 对象空间 id，可空
     * @param displayName     模糊搜索关键词，匹配 display_name 或 api，可空
     * @param types           包含的函数类型列表，可空（空=不限类型）
     * @param excludeTypes    排除的函数类型列表，可空
     * @param publishStatus   发布状态（0 未发布 / 1 已发布），可空
     * @param startDate       创建开始日期 yyyy-MM-dd，可空
     * @param endDate         创建结束日期 yyyy-MM-dd，可空
     * @return 每个 api 最新版本的分页结果
     */
    Page<Function> pageLatestVersion(Page<Function> page,
                                     @Param("ontologySpaceId") Integer ontologySpaceId,
                                     @Param("displayName") String displayName,
                                     @Param("types") List<FunctionTypeEnum> types,
                                     @Param("excludeTypes") List<FunctionTypeEnum> excludeTypes,
                                     @Param("publishStatus") Integer publishStatus,
                                     @Param("startDate") String startDate,
                                     @Param("endDate") String endDate);

    /**
     * 按 api 去重统计函数个数，同一函数的多个版本只计一次，与 {@link #pageLatestVersion} 的展示口径一致
     *
     * @param ontologySpaceIds 对象空间 id 列表，为空时不限空间（统计全库）
     * @return 去重后的函数个数；同一 api 出现在多个空间下也只计一次
     */
    Long countDistinctApi(@Param("ontologySpaceIds") List<Integer> ontologySpaceIds);
}