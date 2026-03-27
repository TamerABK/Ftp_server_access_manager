package org.example.flopbox.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.example.flopbox.models.LogInDetails;
import org.example.flopbox.services.TokenService;
import org.example.flopbox.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private UserService users;
    @Autowired
    private TokenService tokens;

    @Operation(
            summary = "Register user",
            description = "Creates a new user account with the provided credentials."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User registered",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message":"registered"}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "User already exists / invalid input",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"username already exists"}
                                    """)
                    )
            )
    })
    @PostMapping("/")
    public ResponseEntity<String> register(
            @RequestBody(
                    required = true,
                    description = "Registration credentials",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LogInDetails.class),
                            examples = @ExampleObject(
                                    name = "RegisterExample",
                                    value = """
                                            {"username":"alice","password":"secret123"}
                                            """
                            )
                    )
            )
            @org.springframework.web.bind.annotation.RequestBody LogInDetails logInDetails
    ) {
        try {
            users.register(logInDetails);
            return ResponseEntity.ok("{\"message\":\"registered\"}");
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(409).body("{\"error\":\"" + ex.getMessage() + "\"}");
        }
    }

    @Operation(
            summary = "Login",
            description = "Validates credentials and returns an access token if successful."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Authenticated",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"token":"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."}
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid credentials",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"error":"invalid credentials"}
                                    """)
                    )
            )
    })
    @GetMapping("/")
    public ResponseEntity<String> login(
            @RequestBody(
                    required = true,
                    description = "Login credentials",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LogInDetails.class),
                            examples = @ExampleObject(
                                    name = "LoginExample",
                                    value = """
                                            {"username":"alice","password":"secret123"}
                                            """
                            )
                    )
            )
            @org.springframework.web.bind.annotation.RequestBody LogInDetails logInDetails
    ) {
        if (!users.validateCredentials(logInDetails)) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid credentials\"}");
        }
        String token = tokens.createToken(logInDetails.username());
        return ResponseEntity.ok("{\"token\":\"" + token + "\"}");
    }
}
