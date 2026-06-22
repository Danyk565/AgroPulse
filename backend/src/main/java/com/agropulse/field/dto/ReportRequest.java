package com.agropulse.field.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Запрос на формирование отчёта по полю и культуре. */
public record ReportRequest(@NotNull UUID cropId) {
}
