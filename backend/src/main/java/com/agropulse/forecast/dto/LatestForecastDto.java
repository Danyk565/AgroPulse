package com.agropulse.forecast.dto;

import java.time.Instant;
import java.util.UUID;

/** Последний прогноз пользователя (для блока «Последний прогноз» на главном экране). */
public record LatestForecastDto(
        UUID fieldId,
        String fieldName,
        UUID cropId,
        String cropName,
        double yieldValue,
        String unit,
        Instant forecastDate
) {
}
