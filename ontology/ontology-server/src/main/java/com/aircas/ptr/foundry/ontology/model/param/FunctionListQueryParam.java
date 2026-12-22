package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "函数列表查询参数")
public class FunctionListQueryParam {

    @Schema(name = "ontologySpaceId", description = "空间 id", required = true)
    @NotNull(message = "ontologySpaceId is null")
    @SpaceIdVerify
    private Integer ontologySpaceId;

    @Schema(name = "displayName", description = "搜索关键词，模糊匹配函数名称或 api 名，命中其一即返回")
    private String displayName;

    @Schema(name = "types", description = "函数类型（可多值，逗号分隔或重复传参）：CUSTOMIZE / EXTERNAL / BASIC_QUERY / COMPOSITE / CONTAINER。"
            + "传什么查什么，不传=全部类型（含函数编排）", example = "CUSTOMIZE,CONTAINER")
    private List<FunctionTypeEnum> types;

    @Schema(name = "excludeTypes", description = "排除的函数类型列表（逗号分隔），如 BASIC_QUERY,CONTAINER；与 types 同时传时两者都生效")
    private List<FunctionTypeEnum> excludeTypes;

    @Schema(name = "publishStatus", description = "发布状态：0 未发布，1 已发布")
    private Integer publishStatus;

    @Schema(name = "startDate", description = "创建开始日期，格式 yyyy-MM-dd")
    private String startDate;

    @Schema(name = "endDate", description = "创建结束日期，格式 yyyy-MM-dd")
    private String endDate;

    @Schema(name = "pageNum", description = "页号，默认 1")
    @Min(value = 1, message = "pageNum 必须大于 0")
    private Integer pageNum = 1;

    @Schema(name = "pageSize", description = "每页条数，默认 10")
    @Min(value = 1, message = "pageSize 必须大于 0")
    @Max(value = 1000, message = "pageSize 不能超过 1000")
    private Integer pageSize = 10;
}
