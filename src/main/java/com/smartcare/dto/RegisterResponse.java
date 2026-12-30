package com.smartcare.dto;

import com.smartcare.enums.Role;

public record RegisterResponse(
        Long userId,
        Long profileId,
        String name,
        String email,
        Role role,
        String message
) {
}
