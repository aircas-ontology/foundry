package com.aircas.ptr.foundry.topic.model.vo;

import com.aircas.ptr.foundry.topic.model.enums.TopicStatisticTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "实体类型分布")
public class EntityTypeDistributionVO {
    private TopicStatisticTypeEnum topicType;
    private Long topicId;
    private String topicName;
    private Integer ontologySpaceId;
    private Integer total;
    private List<Item> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private String type;
        private String name;
        private Integer count;
    }
}
