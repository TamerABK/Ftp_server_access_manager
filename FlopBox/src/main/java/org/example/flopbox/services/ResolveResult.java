package org.example.flopbox.services;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.servers.Server;
import org.example.flopbox.servers.ServerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerMapping;

public class ResolveResult {

    private final RequestInfo info;
    private final ResponseEntity<String> errorResponse;

    public ResolveResult(RequestInfo info, ResponseEntity<String> errorResponse) {
        this.info = info;
        this.errorResponse = errorResponse;
    }


    public static ResolveResult resolveRequest(String alias, HttpServletRequest request, ServerService serverService) {
        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);
        String folderPath = relativePath.isEmpty() ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return new ResolveResult(null,
                    ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"error\":\"server not found\"}"));
        }
        return new ResolveResult(new RequestInfo(folderPath, server), null);
    }


    public RequestInfo getInfo() {
        return info;
    }

    public ResponseEntity<String> getErrorResponse() {
        return errorResponse;
    }
}