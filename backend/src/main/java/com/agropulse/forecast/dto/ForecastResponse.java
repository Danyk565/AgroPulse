package com.agropulse.forecast.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Результат расчёта прогноза урожайности, возвращаемый клиенту.
 *
 * @param breakdown разложение результата на составляющие (объяснимость модели)
 * @param metrics   ретроспективные метрики качества (могут быть {@code null}, если истории мало)
 */
public record ForecastResponse(
        UUID id,
        UUID fieldId,
        UUID cropId,
        String cropName,
        double yieldValue,
        String unit,
        Instant forecastDate,
        String modelVersion,
        String status,
        ForecastBreakdown breakdown,
        ForecastMetrics metrics
) {
    public record ForecastBreakdown(
            double baseYield,
            double radiationLimited,
            double moistureLimited,
            double nutrientLimited,
            String limitingFactor,
            double weatherFactor,
            double agroFactor,
            boolean weatherApplied,
            boolean agroApplied
    ) {}

    public record ForecastMetrics(
            double mae,
            double rmse,
            double r2,
            int sampleSize
    ) {}
}
