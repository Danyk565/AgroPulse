package com.agropulse.field.dto;

import java.time.Instant;
import java.util.UUID;

/** Сформированный отчёт по полю. */
public record ReportResponse(
        UUID id,
        UUID fieldId,
        String fieldName,
        UUID cropId,
        String cropName,
        Instant generatedAt,
        String riskLevel,
        String summary
) {
}
