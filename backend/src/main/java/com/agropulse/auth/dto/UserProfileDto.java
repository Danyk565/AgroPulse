package com.agropulse.auth.dto;

import java.util.UUID;

public record UserProfileDto(
        UUID id,
        String fullName,
        String email,
        String role,
        String status
) {}
