package org.example.flopbox.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.services.FolderService;
import org.example.flopbox.services.ServerService;
import org.example.flopbox.models.RequestInfo;
import org.example.flopbox.helpers.ResolveResult;
import org.example.flopbox.services.TokenService;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;

import static org.example.flopbox.helpers.ResolveResult.resolveRequest;

@RestController
@RequestMapping("/servers/{alias}/folders")
public class FolderController {

    @Autowired
    private FolderService folderService;

    @Autowired
    private ServerService serverService;

    @Autowired
    private TokenService tokens;

    private String requireUser(String token) {
        if (token == null) return null;
        return tokens.getUsernameForToken(token);
    }

    @Operation(
            summary = "List a folder",
            description = "Lists the contents of the folder on the FTP server configured under the given server alias for the authenticated user. " +
                    "The folder path is taken from the wildcard part of the URL after `/servers/{alias}/folders/`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Folder listed successfully",
                    content = @Content(
                            mediaType = "text/plain",
                            examples = @ExampleObject(value = """
                                    drwxr-xr-x 1 owner group 0 Jan 01 00:00 subfolder
                                    -rw-r--r-- 1 owner group 12 Jan 01 00:00 file.txt
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing authentication token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Server alias not found for user (or folder not found depending on service behavior)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"server not found"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"internal error"}
                                    """)
                    )
            )
    })
    @GetMapping("/**")
    public ResponseEntity<String> getFolder(
            @Parameter(
                    description = "Authentication token identifying the user session.",
                    required = true,
                    example = "a1b2c3d4"
            )
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(
                    description = "Saved server alias (per user).",
                    required = true,
                    example = "home-ftp"
            )
            @PathVariable("alias") String alias,
            @Parameter(
                    description = "Used internally to resolve the wildcard folder path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        Path path = info.folderPath().startsWith("/") ? Path.of(info.folderPath()) : Path.of("/" + info.folderPath());
        String body = folderService.listFolder(info.server(),  String.valueOf(path));
        return ResponseEntity.ok(body);
    }

    @Operation(
            summary = "Create a folder",
            description = "Creates a folder at the resolved path on the FTP server for the authenticated user. " +
                    "The destination path is the wildcard part of the URL after `/servers/{alias}/folders/`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Folder created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"folder created successfully"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing authentication token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Create failed (no permissions or folder already exists)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to create folder no right permissions or folder already exists"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"internal error"}
                                    """)
                    )
            )
    })
    @PostMapping("/**")
    public ResponseEntity<String> makeFolder(
            @Parameter(
                    description = "Authentication token identifying the user session.",
                    required = true,
                    example = "a1b2c3d4"
            )
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(
                    description = "Saved server alias (per user).",
                    required = true,
                    example = "home-ftp"
            )
            @PathVariable("alias") String alias,
            @Parameter(
                    description = "Used internally to resolve the wildcard destination path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = folderService.makeFolder(info.server(),  info.folderPath());
        if (ok) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("{\"message\":\"folder created successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to create folder no right permissions or folder already exists\"}");
        }
    }

    @Operation(
            summary = "Rename a folder",
            description = "Renames the folder at the resolved path on the FTP server for the authenticated user. " +
                    "The source path is the wildcard part of the URL after `/servers/{alias}/folders/`. " +
                    "The new name must be provided via the `name` query parameter."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Folder renamed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"folder renamed successfully","newPath":"/some/path/newFolder"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Missing or empty `name` query parameter",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"missing or empty extra field"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing authentication token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Rename failed (no permissions or folder does not exist)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to rename folder no right permissions or folder doesn't exist"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"internal error"}
                                    """)
                    )
            )
    })
    @PutMapping("/**")
    public ResponseEntity<String> updateFolder(
            @Parameter(
                    description = "Authentication token identifying the user session.",
                    required = true,
                    example = "a1b2c3d4"
            )
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(
                    description = "Saved server alias (per user).",
                    required = true,
                    example = "home-ftp"
            )
            @PathVariable("alias") String alias,
            @Parameter(
                    description = "New folder name (no path).",
                    required = true,
                    example = "renamedFolder"
            )
            @RequestParam("name") String newName,
            @Parameter(
                    description = "Used internally to resolve the wildcard source path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();


        if (newName == null || newName.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"missing or empty extra field\"}");
        }

        String newFolderPath = getNewFolderPath(info.folderPath(), newName);

        boolean ok = folderService.renameFolder(info.server(), info.folderPath(), newFolderPath);

        if (ok) {
            return ResponseEntity.ok("{\"message\":\"folder renamed successfully\",\"newPath\":\"" + newFolderPath + "\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to rename folder no right permissions or folder doesn't exist\"}");
        }
    }

    @Operation(
            summary = "Delete a folder",
            description = "Deletes the folder at the resolved path on the FTP server for the authenticated user. " +
                    "The folder path is taken from the wildcard part of the URL after `/servers/{alias}/folders/`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Folder deleted successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"folder deleted successfully"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing authentication token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Delete failed",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to delete folder"}
                                    """)
                    )
            )
    })
    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFolder(
            @Parameter(
                    description = "Authentication token identifying the user session.",
                    required = true,
                    example = "a1b2c3d4"
            )
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(
                    description = "Saved server alias (per user).",
                    required = true,
                    example = "home-ftp"
            )
            @PathVariable("alias") String alias,
            @Parameter(
                    description = "Used internally to resolve the wildcard folder path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = folderService.deleteFolder(info.server(), info.folderPath());
        if (ok) {
            return ResponseEntity.status(HttpStatus.valueOf(204)).body("{\"message\":\"folder deleted successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\":\"failed to delete folder\"}");
        }
    }

    public static @NonNull String getNewFolderPath(String folderPath, String extra) {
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
