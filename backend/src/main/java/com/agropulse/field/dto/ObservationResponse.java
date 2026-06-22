package com.agropulse.field.dto;

import java.time.Instant;
import java.util.UUID;

/** Наблюдение для отображения в истории по полю. */
public record ObservationResponse(
        UUID id,
        UUID fieldId,
        UUID cropId,
        String cropName,
        Instant observedAt,
        String growthStage,
        Double plantHeight,
        String leafCondition,
        String soilCondition,
        String notes
) {
}
