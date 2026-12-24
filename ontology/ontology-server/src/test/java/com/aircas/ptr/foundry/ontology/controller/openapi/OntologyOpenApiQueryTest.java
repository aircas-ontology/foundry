package com.aircas.ptr.foundry.ontology.controller.openapi;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OpenApiObjectCreateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyLinkInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyPropertyInfoVO;
import com.aircas.ptr.foundry.ontology.model.vo.EntityPropertyDetailVO;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.aircas.ptr.foundry.ontology.service.GlobalSearchService;
import com.aircas.ptr.foundry.ontology.service.OntologyCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologyGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologySpaceService;
import com.aircas.ptr.foundry.ontology.service.OntologyMetaService;
import com.aircas.ptr.foundry.ontology.service.OntologyPropertyService;
import com.aircas.ptr.foundry.ontology.service.FunctionService;
import com.aircas.ptr.foundry.ontology.service.OntologyActionService;
import com.aircas.ptr.foundry.ontology.service.OntologyOpenApiService;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class OntologyOpenApiQueryTest {

    private final AuthorizationService authorization = mock(AuthorizationService.class);
    private final OntologySpaceService spaceService = mock(OntologySpaceService.class);
    private final OntologyPropertyService propertyService = mock(OntologyPropertyService.class);
    private final EntityService entityService = mock(EntityService.class);
    private final OntologyLinkGroupService linkService = mock(OntologyLinkGroupService.class);
    private final OntologyMetaService metaService = mock(OntologyMetaService.class);
    private final FunctionService functionService = mock(FunctionService.class);
    private final OntologyActionService actionService = mock(OntologyActionService.class);
    private final OntologyOpenApiService openApiService = new OntologyOpenApiService(
            authorization, spaceService,
            mock(OntologyGroupService.class), mock(OntologyCategoryService.class),
            propertyService, entityService, linkService, mock(GlobalSearchService.class),
            metaService, functionService, actionService);
    private final OntologyOpenApiController controller = new OntologyOpenApiController(openApiService);

    @BeforeAll
    static void initMybatisMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new Configuration(), "");
        TableInfoHelper.initTableInfo(assistant, OntologyMeta.class);
        TableInfoHelper.initTableInfo(assistant, OntologyProperty.class);
        TableInfoHelper.initTableInfo(assistant, OntologyLinkGroup.class);
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void rejectsRequestsWithoutOpenApiKeyIdentity() {
        assertThrows(BusinessException.class, () -> controller.searchObjects(12, "ship", 1, 20));
        verify(authorization, never()).requireSpacePermission(any(), any(), any());
    }

    @Test
    void createObjectRequiresOpenApiKeyBeforeCallingBusinessService() {
        OpenApiObjectCreateParam param = new OpenApiObjectCreateParam();
        param.setSpaceId(12);
        param.setDisplayName("船舶");
        param.setApiName("Ship");

        assertThrows(BusinessException.class, () -> controller.createObject(param));

        verify(metaService, never()).createOntology(any());
    }

    @Test
    void createObjectConvertsPublicParametersInOpenApiService() {
        openApiUser();
        OpenApiObjectCreateParam param = new OpenApiObjectCreateParam();
        param.setSpaceId(12);
        param.setDisplayName("船舶");
        param.setApiName("Ship");
        when(metaService.createOntology(any())).thenReturn("ship-1");

        controller.createObject(param);

        verify(authorization).requireSpacePermission(12,
                AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.WRITE);
        ArgumentCaptor<OntologyMetaCreateParam> captor = ArgumentCaptor.forClass(OntologyMetaCreateParam.class);
        verify(metaService).createOntology(captor.capture());
        assertEquals(12, captor.getValue().getSpaceId());
        assertEquals("Ship", captor.getValue().getApiName());
    }

    @Test
    void rejectsInstanceQueryBeforeReadingObjectWhenPermissionIsMissing() {
        openApiUser();
        doThrow(new BusinessException("无权访问", HttpStatus.FORBIDDEN)).when(authorization)
                .requireSpacePermission(12, AuthorizationService.ResourceType.OBJECT,
                        AuthorizationService.Operation.READ);

        assertThrows(BusinessException.class, () -> controller.instances(12, "obj", null, null, 1, 20));

        verify(metaService, never()).getOne(any());
        verify(entityService, never()).getEntities(any(), any(), any(), any(), any(), any());
    }

    @Test
    void rejectsObjectIdentifierFromAnotherSpace() {
        openApiUser();
        when(metaService.getOne(any())).thenReturn(null);

        assertThrows(BusinessException.class, () ->
                controller.instances(12, "other-space-object", null, null, 1, 20));

        verify(entityService, never()).getEntities(any(), any(), any(), any(), any(), any());
    }

    @Test
    void rejectsPropertyWhoseObjectIsOutsideRequestedSpace() {
        openApiUser();
        when(propertyService.getOne(any())).thenReturn(OntologyProperty.builder()
                .uniqueIdentifier("prop").ontologyUniqueIdentifier("other-space-object").build());
        when(metaService.getOne(any())).thenReturn(null);

        assertThrows(BusinessException.class, () -> controller.propertyDetail(12, "prop"));

        verify(entityService, never()).getEntities(any(), any(), any(), any(), any(), any());
    }

    @Test
    void propertyDetailDoesNotExposeDatasourceTableOrColumn() {
        openApiUser();
        when(propertyService.getOne(any())).thenReturn(OntologyProperty.builder()
                .uniqueIdentifier("prop").ontologyUniqueIdentifier("obj")
                .isPrimaryKey(0).isTitleKey(0)
                .datasourceId("private_table").datasourceColumnName("private_column").build());
        when(metaService.getOne(any())).thenReturn(OntologyMeta.builder()
                .uniqueIdentifier("obj").ontologySpaceId(12).build());

        Object detail = controller.propertyDetail(12, "prop").getData();

        assertEquals(OntologyPropertyInfoVO.class, detail.getClass());
        assertEquals("prop", ((OntologyPropertyInfoVO) detail).getUniqueIdentifier());
    }

    @Test
    void spaceListUsesActualSpaceReadPermission() {
        openApiUser();
        when(authorization.currentUser()).thenReturn(User.builder().id(7).build());
        when(spaceService.querySpace(eq(0))).thenReturn(List.of(
                OntologySpaceVO.builder().spaceId(12).apiName("unreadable").build(),
                OntologySpaceVO.builder().spaceId(13).apiName("readable").build()));
        when(authorization.getPermissionCodes(12, 7)).thenReturn(Set.of("OBJECT_READ"));
        when(authorization.getPermissionCodes(13, 7)).thenReturn(Set.of("SPACE_READ"));

        var result = (List<?>) controller.spaces(0, null).getData();

        assertEquals(1, result.size());
        assertEquals(13, ((OntologySpaceVO) result.get(0)).getSpaceId());
    }

    @Test
    void relationResultsAreFilteredByRelationSpace() {
        openApiUser();
        when(metaService.getOne(any())).thenReturn(OntologyMeta.builder()
                .uniqueIdentifier("obj").ontologySpaceId(12).build());
        when(linkService.getLinksByOntologyUniqueIdentifier(eq("obj"), any())).thenReturn(List.of(
                OntologyLinkInfoVO.builder().uniqueIdentifier("own-link").build(),
                OntologyLinkInfoVO.builder().uniqueIdentifier("foreign-link").build()));
        when(linkService.list(any(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper.class)))
                .thenReturn(List.of(OntologyLinkGroup.builder()
                .uniqueIdentifier("own-link").ontologySpaceId(12).build()));

        var links = (List<?>) controller.links(12, "obj", "ALL").getData();

        assertEquals(1, links.size());
        assertEquals("own-link", ((OntologyLinkInfoVO) links.get(0)).getUniqueIdentifier());
    }

    @Test
    void instanceDetailReturnsOnlyVisibleProperties() {
        openApiUser();
        when(metaService.getOne(any())).thenReturn(OntologyMeta.builder()
                .uniqueIdentifier("obj").ontologySpaceId(12).build());
        when(propertyService.list(any(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper.class)))
                .thenReturn(List.of(OntologyProperty.builder().uniqueIdentifier("visible").visibility(1).build()));
        when(entityService.getEntityDetail("obj", "pk-1")).thenReturn(List.of(
                EntityPropertyDetailVO.builder().propertyUniqIdentifier("visible")
                        .propertyApiName("name").propertyValues(List.of("ship")).build(),
                EntityPropertyDetailVO.builder().propertyUniqIdentifier("hidden")
                        .propertyApiName("secret").propertyValues(List.of("private-value")).build()));

        var detail = (OntologyOpenApiService.InstanceDetailSummary) controller.instanceDetail(12, "obj", "pk-1").getData();

        assertEquals(1, detail.properties().size());
        assertEquals("visible", detail.properties().get(0).propertyUniqueIdentifier());
    }

    @Test
    void linkDetailRejectsRelationOutsideRequestedSpace() {
        openApiUser();
        when(linkService.getOne(any(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper.class)))
                .thenReturn(null);

        assertThrows(BusinessException.class, () -> controller.linkDetail(12, "foreign-link"));

        verify(linkService, never()).getLinkByUniqueIdentifier(any());
    }

    private void openApiUser() {
        UserContextHolder.set(UserContextDTO.builder().userId(7).username("openapi-user").openApi(true).build());
    }
}
