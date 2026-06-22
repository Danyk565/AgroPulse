package com.agropulse.field.dto;

import java.util.UUID;

/** Культура для справочника. */
public record CropDto(
        UUID id,
        String name,
        String variety,
        String seasonality,
        String logoCode,
        String status
) {
}
