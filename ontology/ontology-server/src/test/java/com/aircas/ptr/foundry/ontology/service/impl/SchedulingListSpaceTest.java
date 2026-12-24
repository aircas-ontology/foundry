package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
import com.aircas.ptr.foundry.ontology.service.ActionHandleRuleService;
import com.aircas.ptr.foundry.ontology.service.ActionHandleTaskService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchedulingListSpaceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, ActionHandleTask.class);
        TableInfoHelper.initTableInfo(assistant, ActionHandleRule.class);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void tasksAndRulesAreFilteredByTheirOwnSpaceId() {
        OntologyActionServiceImpl service = new OntologyActionServiceImpl();
        ActionHandleTaskService taskService = mock(ActionHandleTaskService.class);
        ActionHandleRuleService ruleService = mock(ActionHandleRuleService.class);
        ReflectionTestUtils.setField(service, "actionHandleTaskService", taskService);
        ReflectionTestUtils.setField(service, "actionHandleRuleService", ruleService);
        when(taskService.list(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(ruleService.list(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        service.listScheduling(1, 10, "job", null, 12);

        ArgumentCaptor<LambdaQueryWrapper> taskQuery = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        ArgumentCaptor<LambdaQueryWrapper> ruleQuery = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(taskService).list(taskQuery.capture());
        verify(ruleService).list(ruleQuery.capture());
        assertTrue(taskQuery.getValue().getSqlSegment().contains("ontology_space_id ="));
        assertTrue(ruleQuery.getValue().getSqlSegment().contains("ontology_space_id ="));
        assertTrue(taskQuery.getValue().getParamNameValuePairs().containsValue(12));
        assertTrue(ruleQuery.getValue().getParamNameValuePairs().containsValue(12));
    }

    @Test
    void missingSpaceIdIsRejected() {
        assertThrows(BusinessException.class,
                () -> new OntologyActionServiceImpl().listScheduling(1, 10, null, null, null));
    }
}
