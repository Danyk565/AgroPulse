package com.agropulse.field.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Запрос на создание наблюдения. Обязательны культура и фаза роста (spec FR-006). */
public record ObservationRequest(
        @NotNull UUID cropId,
        @NotBlank String growthStage,
        Double plantHeight,
        String leafCondition,
        String soilCondition,
        String notes,
        String observedAt
) {
}
