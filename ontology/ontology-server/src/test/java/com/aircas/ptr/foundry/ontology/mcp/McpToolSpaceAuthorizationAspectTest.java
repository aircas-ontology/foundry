package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class McpToolSpaceAuthorizationAspectTest {

    @Test
    void skipsMultipartFileDuringArgumentInspection() {
        ObjectMapper objectMapper = mock(ObjectMapper.class);
        SpaceAccessGuard spaceAccessGuard = mock(SpaceAccessGuard.class);
        McpToolSpaceAuthorizationAspect aspect =
                new McpToolSpaceAuthorizationAspect(objectMapper, spaceAccessGuard, mock(AuthorizationService.class));
        MultipartFile file = mock(MultipartFile.class);

        ReflectionTestUtils.invokeMethod(aspect, "checkArgument", "file", file);

        verifyNoInteractions(objectMapper, spaceAccessGuard);
    }

    @Test
    void checksAuthorizationFieldsInsideJsonString() {
        SpaceAccessGuard spaceAccessGuard = mock(SpaceAccessGuard.class);
        McpToolSpaceAuthorizationAspect aspect =
                new McpToolSpaceAuthorizationAspect(new ObjectMapper(), spaceAccessGuard,
                        mock(AuthorizationService.class));
        String json = """
                {"spaceId":"12","query":{"ontologyUniqueIdentifier":"ontology-1"}}
                """;

        ReflectionTestUtils.invokeMethod(aspect, "checkArgument", "paramJson", json);

        verify(spaceAccessGuard).requireSpace(12);
        verify(spaceAccessGuard).requireOntology("ontology-1");
    }

    @Test
    void checksIdentifierArrayInsideJsonString() {
        SpaceAccessGuard spaceAccessGuard = mock(SpaceAccessGuard.class);
        McpToolSpaceAuthorizationAspect aspect =
                new McpToolSpaceAuthorizationAspect(new ObjectMapper(), spaceAccessGuard,
                        mock(AuthorizationService.class));

        ReflectionTestUtils.invokeMethod(aspect, "checkArgument", "ontologyIdentifiersJson",
                "[\"ontology-1\",\"ontology-2\"]");

        verify(spaceAccessGuard).requireOntology("ontology-1");
        verify(spaceAccessGuard).requireOntology("ontology-2");
    }
}
