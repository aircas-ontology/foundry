package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiSpaceQueryParam;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.vo.FunctionDetailVO;
import com.aircas.ptr.foundry.ontology.model.vo.FunctionParameterVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyActionDetailVO;
import com.aircas.ptr.foundry.ontology.model.vo.ActionParamMappingVO;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.FunctionService;
import com.aircas.ptr.foundry.ontology.service.OntologyActionService;
import com.aircas.ptr.foundry.ontology.service.OntologyMetaService;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiService;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OntologyOpenApiSummaryTest {

    private final FunctionService functionService = mock(FunctionService.class);
    private final OntologyActionService actionService = mock(OntologyActionService.class);
    private final OntologyOpenApiService openApiService = new OntologyOpenApiService(
            mock(AuthorizationService.class),
            mock(com.aircas.ptr.foundry.ontology.service.OntologySpaceService.class),
            mock(com.aircas.ptr.foundry.ontology.service.OntologyGroupService.class),
            mock(com.aircas.ptr.foundry.ontology.service.OntologyCategoryService.class),
            mock(com.aircas.ptr.foundry.ontology.service.OntologyPropertyService.class),
            mock(com.aircas.ptr.foundry.ontology.service.EntityService.class),
            mock(com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService.class),
            mock(com.aircas.ptr.foundry.ontology.service.GlobalSearchService.class),
            mock(OntologyMetaService.class), functionService, actionService);
    private final OntologyOpenApiController controller = new OntologyOpenApiController(openApiService);
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void initMybatisMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new Configuration(), "");
        TableInfoHelper.initTableInfo(assistant, Function.class);
        TableInfoHelper.initTableInfo(assistant, OntologyAction.class);
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void functionAndActionListsDoNotExposeSourceOrDefinitions() throws Exception {
        UserContextHolder.set(UserContextDTO.builder().userId(7).openApi(true).build());
        Page<Function> functions = new Page<>();
        functions.setTotal(42);
        functions.setRecords(List.of(Function.builder().api("run").ontologySpaceId(12)
                .code("secret-source-code").dockerConfig("secret-docker-config").build()));
        when(functionService.page(any(), any())).thenReturn(functions);
        Page<OntologyAction> actions = new Page<>();
        actions.setTotal(21);
        actions.setRecords(List.of(OntologyAction.builder().api("act").ontologySpaceId(12)
                .definition("secret-tree-definition").build()));
        when(actionService.page(any(), any())).thenReturn(actions);
        OpenApiSpaceQueryParam param = new OpenApiSpaceQueryParam();
        param.setSpaceId(12);

        String functionJson = json.writeValueAsString(controller.listFunctions(param, null, 1, 20));
        String actionJson = json.writeValueAsString(controller.listActions(param, null, 1, 20));

        assertTrue(functionJson.contains("run"));
        assertFalse(functionJson.contains("secret-source-code"));
        assertFalse(functionJson.contains("secret-docker-config"));
        assertTrue(functionJson.contains("\"total\":42"));
        assertTrue(actionJson.contains("act"));
        assertFalse(actionJson.contains("secret-tree-definition"));
        assertTrue(actionJson.contains("\"total\":21"));
    }

    @Test
    void detailsExposeParameterNamesWithoutExecutableSourceOrFixedValues() throws Exception {
        UserContextHolder.set(UserContextDTO.builder().userId(7).openApi(true).build());
        when(functionService.getFunctionDetailByApi(12, "run", "1.0.0"))
                .thenReturn(FunctionDetailVO.builder()
                        .functionApi("run").version("1.0.0")
                        .code("secret-source-code")
                        .params(List.of(FunctionParameterVO.builder().paramName("target").paramType("STRING").build()))
                        .build());
        when(actionService.getOne(any())).thenReturn(OntologyAction.builder()
                .api("act").ontologySpaceId(12).build());
        when(actionService.getActionByApi(12, "act"))
                .thenReturn(OntologyActionDetailVO.builder().actionApi("act")
                        .mappingIns(List.of(ActionParamMappingVO.builder()
                                .parameterName("input").sourceType(ActionParamSourceEnum.FIXED)
                                .sourceConfig("secret-fixed-value").build()))
                        .build());

        String functionJson = json.writeValueAsString(controller.functionDetail(12, "run", "1.0.0"));
        String actionJson = json.writeValueAsString(controller.actionDetail(12, "act"));

        assertTrue(functionJson.contains("target"));
        assertFalse(functionJson.contains("secret-source-code"));
        assertTrue(actionJson.contains("input"));
        assertFalse(actionJson.contains("secret-fixed-value"));
    }
}
