package org.example.flopbox.helpers;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.models.RequestInfo;
import org.example.flopbox.models.Server;
import org.example.flopbox.services.ServerService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResolveResultTest {

    @Test
    void resolveRequest_missingToken_returnsUnauthorized() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE)).thenReturn("/api/servers/a/folders/");
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn("/api/servers/{alias}/folders/**");

        ServerService serverService = mock(ServerService.class);

        ResolveResult rr = ResolveResult.resolveRequest("a", request, serverService, "  ");

        assertNull(rr.getInfo());

        ResponseEntity<String> err = rr.getErrorResponse();
        assertNotNull(err);
        assertEquals(HttpStatus.UNAUTHORIZED, err.getStatusCode());
        assertEquals("{\"error\":\"missing or empty token\"}", err.getBody());

        verifyNoInteractions(serverService);
    }

    @Test
    void resolveRequest_serverNotFound_returnsNotFound() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE)).thenReturn("/api/servers/a/folders/sub/dir");
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn("/api/servers/{alias}/folders/**");

        ServerService serverService = mock(ServerService.class);
        when(serverService.findByAliasForUser("tkn", "a")).thenReturn(List.of());

        ResolveResult rr = ResolveResult.resolveRequest("a", request, serverService, "tkn");

        assertNull(rr.getInfo());

        ResponseEntity<String> err = rr.getErrorResponse();
        assertNotNull(err);
        assertEquals(HttpStatus.NOT_FOUND, err.getStatusCode());
        assertEquals("{\"error\":\"server not found\"}", err.getBody());

        verify(serverService).findByAliasForUser("tkn", "a");
        verifyNoMoreInteractions(serverService);
    }

    @Test
    void resolveRequest_success_populatesRequestInfo_andNoError() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE)).thenReturn("/api/servers/a/folders/sub/dir");
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn("/api/servers/{alias}/folders/**");

        ServerService serverService = mock(ServerService.class);
        Server server = mock(Server.class);
        when(serverService.findByAliasForUser("tkn", "a")).thenReturn(List.of(server));

        ResolveResult rr = ResolveResult.resolveRequest("a", request, serverService, "tkn");

        assertNull(rr.getErrorResponse());

        RequestInfo info = rr.getInfo();
        assertNotNull(info);
        assertEquals("sub/dir", info.folderPath());
        assertSame(server, info.server());

        verify(serverService).findByAliasForUser("tkn", "a");
        verifyNoMoreInteractions(serverService);
    }

    @Test
    void resolveRequest_success_whenRelativePathEmpty_mapsToRootSlash() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE)).thenReturn("/api/servers/a/folders/");
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn("/api/servers/{alias}/folders/**");

        ServerService serverService = mock(ServerService.class);
        Server server = mock(Server.class);
        when(serverService.findByAliasForUser("tkn", "a")).thenReturn(List.of(server));

        ResolveResult rr = ResolveResult.resolveRequest("a", request, serverService, "tkn");

        assertNull(rr.getErrorResponse());

        RequestInfo info = rr.getInfo();
        assertNotNull(info);
        assertEquals("/", info.folderPath());
        assertSame(server, info.server());
    }
}
