package com.agropulse.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Запрос на создание учётной записи. */
public record CreateUserRequest(
        @NotBlank String login,
        @NotBlank String fullName,
        String email,
        @NotBlank String role,
        @NotBlank @Size(min = 8, message = "Пароль не короче 8 символов") String password
) {
}
