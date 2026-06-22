package com.agropulse.forecast.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Запрос на формирование прогноза: культура, для которой выполняется расчёт. */
public record ForecastRequest(
        @NotNull UUID cropId
) {
}
