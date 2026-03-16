package org.example.flopbox.folders;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.servers.Server;
import org.example.flopbox.servers.ServerService;
import org.example.flopbox.services.RequestInfo;
import org.example.flopbox.services.ResolveResult;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerMapping;

import java.nio.file.Path;

import static org.example.flopbox.services.ResolveResult.resolveRequest;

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

        ResolveResult rr = resolveRequest(alias, request,serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        Path path = info.getFolderPath().startsWith("/") ? Path.of(info.getFolderPath()) : Path.of("/" + info.getFolderPath());
        String body = folderService.listFolder(info.getServer(), logInDetails, String.valueOf(path));
        return ResponseEntity.ok(body);
    }

    @PostMapping("/**")
    public ResponseEntity<String> makeFolder(@PathVariable("alias") String alias,
                                             HttpServletRequest request,
                                             @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = folderService.makeFolder(info.getServer(), logInDetails, info.getFolderPath());
        if (ok) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("{\"message\":\"folder created successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to create folder no right permissions or folder already exists\"}");
        }
    }

    @PutMapping("/**")
    public ResponseEntity<String> updateFolder(@PathVariable("alias") String alias,
                                               HttpServletRequest request,
                                               @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        String extra = logInDetails.getExtra();
        if (extra == null || extra.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"missing or empty extra field\"}");
        }

        String newFolderPath = getNewFolderPath(info.getFolderPath(), extra);

        boolean ok = folderService.renameFolder(info.getServer(), logInDetails, info.getFolderPath(), newFolderPath);

        if (ok) {
            return ResponseEntity.ok("{\"message\":\"folder renamed successfully\",\"newPath\":\"" + newFolderPath + "\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to rename folder no right permissions or folder doesn't exist\"}");
        }
    }

    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFolder(@PathVariable("alias") String alias,
                                               HttpServletRequest request,
                                               @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = folderService.deleteFolder(info.getServer(), logInDetails, info.getFolderPath());
        if (ok) {
            return ResponseEntity.status(HttpStatus.valueOf(204)).body("{\"message\":\"folder deleted successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\":\"failed to delete folder\"}");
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
}
