package com.aircas.ptr.foundry.ontology.model.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 稳定分页返回结构。字段名沿用 MyBatis-Plus Page 的序列化名（records/total/size/current/pages），
 * 只去掉 orders/optimizeCountSql/searchCount 等内部字段。
 */
@Schema(description = "分页结果")
public record PageResult<T>(
        @Schema(description = "当前页记录")
        List<T> records,
        @Schema(description = "总记录数")
        long total,
        @Schema(description = "每页条数")
        long size,
        @Schema(description = "当前页码，从 1 开始")
        long current,
        @Schema(description = "总页数")
        long pages) {

    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(),
                page.getCurrent(), page.getPages());
    }
}
