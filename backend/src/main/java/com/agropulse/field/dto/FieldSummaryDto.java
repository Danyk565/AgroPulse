package com.agropulse.field.dto;

import java.util.UUID;

/**
 * Краткая карточка поля для списка «Мои поля», включает текущую культуру сезона,
 * чтобы клиент мог сразу запросить по ней прогноз.
 */
public record FieldSummaryDto(
        UUID id,
        String name,
        String locationLabel,
        String soilType,
        Double latitude,
        Double longitude,
        double area,
        UUID cropId,
        String cropName,
        Integer seasonYear,
        String npkAvailable,
        Double plantingDensity,
        Double leafArea
) {
}
