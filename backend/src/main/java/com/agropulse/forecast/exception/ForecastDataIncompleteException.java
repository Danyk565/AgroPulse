package com.agropulse.forecast.exception;

import java.util.List;

/**
 * Бросается, когда для расчёта прогноза не хватает обязательных исходных данных.
 * Обрабатывается как HTTP 409 Conflict с перечнем недостающих категорий (см. spec FR-011).
 */
public class ForecastDataIncompleteException extends RuntimeException {

    private final List<String> missingData;

    public ForecastDataIncompleteException(List<String> missingData) {
        super("Insufficient data for forecast: " + String.join(", ", missingData));
        this.missingData = missingData;
    }

    public List<String> getMissingData() {
        return missingData;
    }
}
