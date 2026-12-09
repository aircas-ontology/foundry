package com.aircas.ptr.foundry.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * 引用了指定行为的行为树，按行为反查树时使用。
 */
@Data
@SuperBuilder
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "引用了指定行为的行为树")
public class ActionTreeReferencingVO {

    @Schema(name = "id", description = "行为树 id，对应 ontology_action.id", example = "12")
    private Long id;

    @Schema(name = "actionApi", description = "行为树 api", example = "tree.patrol")
    private String actionApi;

    @Schema(name = "displayName", description = "行为树显示名称", example = "巡逻编排")
    private String displayName;

    @Schema(name = "description", description = "行为树描述")
    private String description;

    @Schema(name = "status", description = "状态：2 草稿（建主题时不可选）/ 1 已发布", example = "1")
    private Integer status;

    @Schema(name = "referencedActionApis", description = "这棵树的节点里绑定、且命中本次查询条件的行为 api", example = "[\"act.ship.track\"]")
    private List<String> referencedActionApis;
}
