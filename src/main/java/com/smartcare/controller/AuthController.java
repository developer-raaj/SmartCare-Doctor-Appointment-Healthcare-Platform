package com.smartcare.controller;

import com.smartcare.dto.DoctorRegisterRequest;
import com.smartcare.dto.PatientRegisterRequest;
import com.smartcare.dto.RegisterResponse;
import com.smartcare.security.JwtService;
import com.smartcare.security.TokenBlacklist;
import com.smartcare.serviceimpl.RegistrationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestHeader;
import com.smartcare.dto.LoginRequest;
import com.smartcare.dto.LoginResponse;
import com.smartcare.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "Authentication",
        description = "APIs for user registration and JWT authentication"
)
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;
    private final JwtService jwtService;
    private final TokenBlacklist tokenBlacklist;

    public AuthController(AuthService authService,
                          RegistrationService registrationService,
                          JwtService jwtService,
                          TokenBlacklist tokenBlacklist) {
        this.authService = authService;
        this.registrationService = registrationService;
        this.jwtService = jwtService;
        this.tokenBlacklist = tokenBlacklist;
    }

    @PostMapping("/register/patient")
    public ResponseEntity<RegisterResponse> registerPatient(
            @Valid @RequestBody PatientRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.registerPatient(request));
    }

    @PostMapping("/register/doctor")
    public ResponseEntity<RegisterResponse> registerDoctor(
            @Valid @RequestBody DoctorRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.registerDoctor(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @RequestHeader(value = "Authorization", required = false) String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token is required");
        }
        String token = header.substring(7);
        try {
            tokenBlacklist.add(token, jwtService.extractExpiration(token));
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");
        }
        return ResponseEntity.ok("Logged out successfully");
    }

    @Operation(
            summary = "User Login",
            description = "Authenticate user using email and password and generate JWT token."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid email or password"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
}
