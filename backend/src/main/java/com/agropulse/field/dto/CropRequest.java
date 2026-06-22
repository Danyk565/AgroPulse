package com.agropulse.field.dto;

import jakarta.validation.constraints.NotBlank;

/** Создание/изменение культуры. */
public record CropRequest(
        @NotBlank String name,
        String variety,
        String seasonality,
        String logoCode
) {
}
