package com.agropulse.field.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Создание агротехнического мероприятия (удобрение/орошение/пестицид). */
public record OperationRequest(
        @NotNull UUID cropId,
        @NotBlank String operationType,
        String operationDate,
        String productName,
        Double dose,
        String doseUnit,
        String method,
        String notes
) {
}
