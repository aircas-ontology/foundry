package com.aircas.ptr.foundry.ontology.model.vo;

import java.util.List;
import java.util.Map;

public record SpacePushTopicBackfillVO(List<String> created, List<String> existing, Map<String, String> failed) {
}
