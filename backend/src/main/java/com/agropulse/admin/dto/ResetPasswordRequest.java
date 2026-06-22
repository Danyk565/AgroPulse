package com.agropulse.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Запрос на сброс пароля пользователя. */
public record ResetPasswordRequest(
        @NotBlank @Size(min = 8, message = "Пароль не короче 8 символов") String password
) {
}
