package com.agropulse.field.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Агротехническое мероприятие для истории по полю. */
public record OperationResponse(
        UUID id,
        UUID cropId,
        String cropName,
        String operationType,
        LocalDate operationDate,
        String productName,
        Double dose,
        String doseUnit,
        String method,
        String notes
) {
}
