package com.agropulse.admin.dto;

import java.time.Instant;
import java.util.UUID;

/** Учётная запись для административного списка пользователей. */
public record AdminUserDto(
        UUID id,
        String login,
        String fullName,
        String email,
        String role,
        String status,
        Instant lastLoginAt
) {
}
