package com.agropulse.admin.dto;

/** Запрос на изменение учётной записи (любое поле может быть null — тогда не меняется). */
public record UpdateUserRequest(
        String fullName,
        String email,
        String role
) {
}
