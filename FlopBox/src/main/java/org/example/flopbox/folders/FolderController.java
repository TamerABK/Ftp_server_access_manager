package org.example.flopbox.folders;


import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.servers.Server;
import org.example.flopbox.servers.ServerService;
import org.jspecify.annotations.NonNull;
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

    //TODO: implement update folder (rename), and accurate response codes for each endpoint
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

        String folderPath = relativePath.isEmpty() ? "/" : relativePath;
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

        String folderPath = relativePath.isEmpty() ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        boolean ok = folderService.makeFolder(server, logInDetails, folderPath);
        if(ok) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("{\"message\":\"folder created successfully\"}");
        }else{
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to create folder no right permissions or folder already exists\"}");
        }
    }

    @PutMapping("/**")
    public ResponseEntity<String> updateFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {
        
        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = relativePath.isEmpty() ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        String extra = logInDetails.getExtra();
        if (extra == null || extra.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"missing or empty extra field\"}");
        }

        String newFolderPath = getNewFolderPath(folderPath, extra);

        boolean ok = folderService.renameFolder(server, logInDetails, folderPath, newFolderPath );
        
        if(ok) {
            return ResponseEntity.ok("{\"message\":\"folder renamed successfully\"}");
        }else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to rename folder no right permissions or folder doesn't exist\"}");
        }
    }

    private static @NonNull String getNewFolderPath(String folderPath, String extra) {
        Path currentPath = folderPath.startsWith("/") ? Path.of(folderPath) : Path.of("/" + folderPath);
        Path parent = currentPath.getParent();

        String newFolderPath;
        if (parent == null || parent.toString().isBlank() || parent.toString().equals("/")) {
            newFolderPath = "/" + extra;
        } else {

            String parentStr = parent.toString().replace("\\", "/");
            newFolderPath = parentStr.endsWith("/") ? parentStr + extra : parentStr + "/" + extra;
        }
        return newFolderPath;
    }

    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFolder(@PathVariable("alias") String alias,
                                            HttpServletRequest request,
                                            @RequestBody LogInDetails logInDetails) throws Exception {

        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String folderPath = relativePath.isEmpty() ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("{\"error\":\"server not found\"}");
        }

        boolean ok = folderService.deleteFolder(server, logInDetails, folderPath);
        if(ok) {
            return ResponseEntity.status(HttpStatus.valueOf(204)).body("{\"message\":\"folder deleted successfully\"}");
        }else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\":\"failed to delete folder\"}");
        }
    }
}
