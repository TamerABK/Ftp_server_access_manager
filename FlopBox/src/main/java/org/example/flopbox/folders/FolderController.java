package org.example.flopbox.folders;


import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.servers.Server;
import org.example.flopbox.servers.ServerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerMapping;

import java.nio.file.Path;

@RestController
@RequestMapping("/servers/{alias}/folders")
public class FolderController {

    @Autowired
    private FolderService folderService;

    @Autowired
    private ServerService serverService;

    @GetMapping("/**")
    public ResponseEntity<String> getFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {

        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = (relativePath == null || relativePath.isEmpty()) ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        Path path = folderPath.startsWith("/") ? Path.of(folderPath) : Path.of("/" + folderPath);
        String body = folderService.listFolder(server, logInDetails, String.valueOf(path));
        return ResponseEntity.ok(body);
    }

    @PostMapping("/**")
    public ResponseEntity<String> makeFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {


        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = (relativePath == null || relativePath.isEmpty()) ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        boolean ok = folderService.makeFolder(server, logInDetails, folderPath);
        if(ok) {
            return ResponseEntity.ok("{\"message\":\"folder created successfully\"}");
        }else{
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\":\"failed to create folder\"}");
        }
    }

    @PutMapping("/**")
    public ResponseEntity<String> updateFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {
        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = (relativePath == null || relativePath.isEmpty()) ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        return ResponseEntity.ok("{\"message\":\"folder update not implemented yet\"}");
    }

    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {
        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = (relativePath == null || relativePath.isEmpty()) ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        boolean ok = folderService.deleteFolder(server, logInDetails, folderPath);
        if(ok) {
            return ResponseEntity.ok("{\"message\":\"folder deleted successfully\"}");
        }else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\":\"failed to delete folder\"}");
        }
    }
}
