package org.example.flopbox.helpers;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.models.RequestInfo;
import org.example.flopbox.models.Server;
import org.example.flopbox.services.ServerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

public class ResolveResult {

    private final RequestInfo info;
    private final ResponseEntity<String> errorResponse;

    public ResolveResult(RequestInfo info, ResponseEntity<String> errorResponse) {
        this.info = info;
        this.errorResponse = errorResponse;
    }

    public static ResolveResult resolveRequest(String alias, HttpServletRequest request, ServerService serverService, String token) {
        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);
        String folderPath = relativePath.isEmpty() ? "/" : relativePath;

        if (token == null || token.isBlank()) {
            return new ResolveResult(null,
                    ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"missing or empty token\"}"));
        }

        List<Server> matches = serverService.findByAliasForUser(token, alias);
        if (matches == null || matches.isEmpty()) {
            return new ResolveResult(null,
                    ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"error\":\"server not found\"}"));
        }

        Server server = matches.getFirst();
        return new ResolveResult(new RequestInfo(folderPath, server), null);
    }

    public RequestInfo getInfo() {
        return info;
    }

    public ResponseEntity<String> getErrorResponse() {
        return errorResponse;
    }
}
