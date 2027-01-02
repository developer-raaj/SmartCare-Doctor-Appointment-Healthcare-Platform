package com.smartcare.dto;

import com.smartcare.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Schema(description = "Authentication response containing JWT token and user information")
public class LoginResponse {

    @Schema(description = "JWT authentication token", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    @Schema(description = "Authentication scheme", example = "Bearer")
    private String tokenType;

    @Schema(description = "Unique user ID", example = "1")
    private Long userId;

    @Schema(description = "User's full name", example = "Test Patient")
    private String name;

    @Schema(description = "Registered email address", example = "patient@smartcare.com")
    private String email;

    @Schema(description = "User role", example = "PATIENT")
    private Role role;
}
