package org.example.flopbox.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.example.flopbox.models.Server;
import org.example.flopbox.services.ServerService;
import org.example.flopbox.services.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/servers")
public class ServerController {
    @Autowired
    private TokenService tokens;
    @Autowired
    private ServerService userServers;

    private String requireUser(String token) {
        if (token == null) return null;
        return tokens.getUsernameForToken(token);
    }

    @Operation(
            summary = "Add server",
            description = "Adds a new FTP server configuration for the authenticated user. Alias must be unique per user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Server added",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"server added"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing auth token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Alias already exists for this user",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"server with this alias already exists"}
                                    """)
                    )
            )
    })
    @PostMapping("/")
    public ResponseEntity<String> add(
            @Parameter(description = "Authentication token.", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @RequestBody(
                    required = true,
                    description = "Server definition to store.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Server.class),
                            examples = @ExampleObject(
                                    name = "AddServerExample",
                                    value = """
                                            {
                                              "alias": "home-ftp",
                                              "address": "ftp.example.com",
                                              "port": 21,
                                              "username": "alice",
                                              "password": "secret123"
                                            }
                                            """
                            )
                    )
            )
            @org.springframework.web.bind.annotation.RequestBody Server server
    ) {
        String user = requireUser(token);
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid token\"}");
        try {
            userServers.addServerForUser(user, server);
            return ResponseEntity.ok("{\"message\":\"server added\"}");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("{\"error\":\"server with this alias already exists\"}");
        }
    }

    @Operation(
            summary = "List servers",
            description = "Returns the saved server configurations for the authenticated user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Servers returned",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "servers":[
                                        {"alias":"home-ftp","address":"ftp.example.com","port":21}
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing auth token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            )
    })
    @GetMapping("/")
    public ResponseEntity<Object> list(
            @Parameter(description = "Authentication token.", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
            @RequestHeader(value = "X-Auth-Token", required = true) String token
    ) {
        String user = requireUser(token);
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid token\"}");

        return ResponseEntity.ok(userServers.toString(user));
    }

    @Operation(
            summary = "Lookup file/folder by name across servers",
            description = "Searches all saved servers for the authenticated user and returns matches containing the given filename."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Matches returned",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "matches": [
                                        "home-ftp/files//docs/report.pdf",
                                        "home-ftp/folders//docs/report.pdf"
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing auth token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            )
    })
    @GetMapping("/lookup/{filename}")
    public ResponseEntity<Object> lookup(
            @Parameter(description = "Authentication token.", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(description = "Filename to search for (exact match).", required = true, example = "report.pdf")
            @PathVariable String filename
    ) throws Exception {
        String user = requireUser(token);
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid token\"}");
        List<Server> servers = userServers.listForUser(user);

        List<String> found = userServers.findFilesFromServers(servers, filename);

        StringBuilder sb = new StringBuilder();
        sb.append("{\n\t\"matches\": [\n");
        for (int i = 0; i < found.size(); i++) {
            sb.append("\t\t\"").append(found.get(i)).append("\"");
            if (i < found.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("\t]\n}");

        return ResponseEntity.ok(sb.toString());
    }

    @Operation(
            summary = "Update server",
            description = "Updates an existing server configuration for the authenticated user by alias. If alias does not exist, it is added."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Server updated",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"server updated"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing auth token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            )
    })
    @PutMapping("/")
    public ResponseEntity<String> update(
            @Parameter(description = "Authentication token.", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @RequestBody(
                    required = true,
                    description = "Updated server definition (matched by alias).",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Server.class),
                            examples = @ExampleObject(
                                    name = "UpdateServerExample",
                                    value = """
                                            {
                                              "alias": "home-ftp",
                                              "address": "ftp.example.com",
                                              "port": 21,
                                              "username": "alice",
                                              "password": "newSecret123"
                                            }
                                            """
                            )
                    )
            )
            @org.springframework.web.bind.annotation.RequestBody Server server
    ) {
        String user = requireUser(token);
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid token\"}");
        userServers.updateServerForUser(user, server);
        return ResponseEntity.ok("{\"message\":\"server updated\"}");
    }

    @Operation(
            summary = "Delete server",
            description = "Deletes a saved server configuration for the authenticated user by alias."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Server deleted",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"server deleted"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid or missing auth token",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid token"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Alias not found",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"not found"}
                                    """)
                    )
            )
    })
    @DeleteMapping("/{alias}")
    public ResponseEntity<String> delete(
            @Parameter(description = "Authentication token.", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
            @RequestHeader(value = "X-Auth-Token", required = true) String token,
            @Parameter(description = "Server alias to delete.", required = true, example = "home-ftp")
            @PathVariable String alias
    ) {
        String user = requireUser(token);
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid token\"}");
        boolean ok = userServers.deleteByAliasForUser(user, alias);
        if (!ok) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"error\":\"not found\"}");
        return ResponseEntity.ok("{\"message\":\"server deleted\"}");
    }
}
