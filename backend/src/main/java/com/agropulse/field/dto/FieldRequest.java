package com.agropulse.field.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

/** Создание/изменение поля (атрибуты ВКР: название, координаты, площадь, тип почвы, культура сезона). */
public record FieldRequest(
        @NotBlank String name,
        String locationLabel,
        @Positive double area,
        String soilType,
        Double latitude,
        Double longitude,
        UUID cropId,
        String npkAvailable,
        Double plantingDensity,
        Double leafArea
) {
}
