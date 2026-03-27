package org.example.flopbox.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.models.File;
import org.example.flopbox.models.RequestInfo;
import org.example.flopbox.helpers.ResolveResult;
import org.example.flopbox.services.FileService;
import org.example.flopbox.services.ServerService;
import org.example.flopbox.services.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.io.OutputStream;

import static org.example.flopbox.controllers.FolderController.getNewFolderPath;
import static org.example.flopbox.helpers.ResolveResult.resolveRequest;

@RestController
@RequestMapping("/servers/{alias}/files")
public class FileController {

    @Autowired
    private FileService fileService;
    @Autowired
    private ServerService serverService;
    @Autowired
    private TokenService tokens;

    private String requireUser(String token) {
        if (token == null) return null;
        return tokens.getUsernameForToken(token);
    }

    @Operation(
            summary = "Download a file",
            description = "Streams the requested file from the FTP server configured under the given server alias for the authenticated user. " +
                    "The file path is taken from the wildcard part of the URL after `/servers/{alias}/files/`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "File streamed successfully",
                    content = @Content(
                            mediaType = "application/octet-stream",
                            schema = @Schema(type = "string", format = "binary")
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
                    description = "File not found",
                    content = @Content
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
    public ResponseEntity<StreamingResponseBody> getFile(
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
                    description = "Used internally to resolve the wildcard file path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return ResponseEntity.status(rr.getErrorResponse().getStatusCode()).body(null);
        RequestInfo info = rr.getInfo();

        File fr = fileService.getFile(info.server(), info.folderPath());
        if (fr == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        HttpHeaders headers = new HttpHeaders();
        fr.getContentType().ifPresent(ct -> headers.set(HttpHeaders.CONTENT_TYPE, ct));
        if (fr.getContentLength() >= 0) {
            headers.setContentLength(fr.getContentLength());
        }
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fr.getFilename() + "\"");

        StreamingResponseBody stream = (OutputStream out) -> {
            try (InputStream in = fr.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
        };

        return ResponseEntity.ok().headers(headers).body(stream);
    }

    @Operation(
            summary = "Upload a file",
            description = "Uploads a file to the resolved path on the FTP server for the authenticated user. " +
                    "The destination path is the wildcard part of the URL after `/servers/{alias}/files/`. " +
                    "The file content must be provided as multipart form field named `file`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "File uploaded successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"file uploaded successfully"}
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
                    description = "Upload failed (no permissions or file already exists)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to upload file no right permissions or file already exists"}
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
    @PostMapping(path = "/**", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadFile(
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
            HttpServletRequest request,
            @Parameter(
                    description = "Multipart file content (form field name: `file`).",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @Schema(type = "string", format = "binary")
                    )
            )
            @RequestPart("file") MultipartFile file
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = fileService.uploadFile(info.server(), info.folderPath(), file.getInputStream());
        if (ok) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("{\"message\":\"file uploaded successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("{\"error\":\"failed to upload file no right permissions or file already exists\"}");
        }
    }

    @Operation(
            summary = "Rename a file",
            description = "Renames the file at the resolved path on the FTP server for the authenticated user. " +
                    "The source path is the wildcard part of the URL after `/servers/{alias}/files/`. " +
                    "The new name must be provided via the `name` query parameter."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "File renamed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"file renamed successfully","newPath":"/some/path/newName.txt"}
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
                    description = "Rename failed (no permissions or file does not exist)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to rename file no right permissions or file doesn't exist"}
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
    public ResponseEntity<String> updateFile(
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
                    description = "New filename (no path).",
                    required = true,
                    example = "renamed.txt"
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

        boolean ok = fileService.renameFile(info.server(), info.folderPath(), newName);

        if (ok) {
            return ResponseEntity.ok("{\"message\":\"file renamed successfully\",\"newPath\":\"" + newFolderPath + "\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to rename file no right permissions or file doesn't exist\"}");
        }
    }

    @Operation(
            summary = "Delete a file",
            description = "Deletes the file at the resolved path on the FTP server for the authenticated user. " +
                    "The file path is taken from the wildcard part of the URL after `/servers/{alias}/files/`."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "File deleted successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"file deleted successfully"}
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
                    description = "Delete failed (no permissions or file does not exist)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"failed to delete file no right permissions or file does not exist"}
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
    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFile(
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
                    description = "Used internally to resolve the wildcard file path from the URL.",
                    hidden = true
            )
            HttpServletRequest request
    ) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService, requireUser(token));
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = fileService.deleteFile(info.server(), info.folderPath());
        if (ok) {
            return ResponseEntity.ok("{\"message\":\"file deleted successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to delete file no right permissions or file does not exist\"}");
        }
    }
}
