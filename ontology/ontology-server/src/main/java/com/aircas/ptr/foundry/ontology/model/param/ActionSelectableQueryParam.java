package com.aircas.ptr.foundry.ontology.model.param;

import com.aircas.ptr.foundry.ontology.controller.validator.SpaceIdVerify;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.SuperBuilder;

import java.util.List;
import jakarta.validation.constraints.NotNull;

@Schema(description = "主题新建：按属性、关系、对象和函数查询已发布行为")
@Data
@SuperBuilder
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class ActionSelectableQueryParam {

    @Schema(name = "ontologySpaceId", description = "对象空间id", example = "156", required = true)
    @NotNull(message = "ontologySpaceId is null")
    @SpaceIdVerify
    private Integer ontologySpaceId;

    @Schema(name = "ontologyIdentifiers", description = "对象编号列表，元素内也可用逗号分隔多个",
            example = "[\"3f2a9c1e-7b4d-4a86-9e21-5c8d1f0a6b34\"]")
    private List<String> ontologyIdentifiers;

    @Schema(name = "functionApis", description = "函数编号（函数api）列表，元素内也可用逗号分隔多个",
            example = "[\"uav_track_predict\"]")
    private List<String> functionApis;

    @Schema(name = "propertyIdentifiers", description = "属性编号（属性唯一标识）列表，元素内也可用逗号分隔多个；行为引用到其中任一属性才算命中",
            example = "[\"a5e8c206-3f17-4d92-8b74-1c6f9d3e5028\"]")
    private List<String> propertyIdentifiers;

    @Schema(name = "linkIdentifiers", description = "关系编号（关系唯一标识）列表，元素内也可用逗号分隔多个；行为绑定到其中任一关系才算命中",
            example = "[\"9c41d2b7-0e58-4f3a-8d61-2b7e4a95c108\"]")
    private List<String> linkIdentifiers;
}
