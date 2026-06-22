package com.agropulse.forecast.dto;

import java.time.Instant;
import java.util.UUID;

/** Элемент истории прогнозов по полю. */
public record ForecastHistoryItem(
        UUID id,
        UUID cropId,
        String cropName,
        double yieldValue,
        String unit,
        Instant forecastDate,
        String modelVersion,
        String status
) {
}
