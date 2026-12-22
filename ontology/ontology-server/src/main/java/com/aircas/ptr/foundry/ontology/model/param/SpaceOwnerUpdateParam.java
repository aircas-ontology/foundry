package com.aircas.ptr.foundry.ontology.model.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "空间 Owner 集合参数")
public class SpaceOwnerUpdateParam {

    @NotEmpty
    @Schema(description = "Owner 用户 ID，至少一个")
    private List<Integer> userIds;
}
