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

@Schema(description = "主题创建：按已选行为反查引用了它们的行为树")
@Data
@SuperBuilder
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class ActionTreeReferencingQueryParam {

    @Schema(name = "ontologySpaceId", description = "对象空间id", example = "156", required = true)
    @NotNull(message = "ontologySpaceId is null")
    @SpaceIdVerify
    private Integer ontologySpaceId;

    @Schema(name = "actionIds", description = "行为 id 列表（ontology_action.id），与 actionApis 合并", example = "[138,201]")
    private List<Long> actionIds;

    @Schema(name = "actionApis", description = "行为 api 列表，元素内也可用逗号分隔多个；与 actionIds 合并",
            example = "[\"uav_track_predict\"]")
    private List<String> actionApis;
}
