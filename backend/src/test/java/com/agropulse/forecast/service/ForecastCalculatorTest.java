package com.agropulse.forecast.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agropulse.forecast.service.ForecastCalculator.HistoryPoint;
import com.agropulse.forecast.service.ForecastCalculator.Inputs;
import com.agropulse.forecast.service.ForecastCalculator.Result;
import java.util.List;
import org.junit.jupiter.api.Test;

class ForecastCalculatorTest {

    private final ForecastCalculator calculator = new ForecastCalculator();

    private static final List<HistoryPoint> WHEAT_HISTORY = List.of(
            new HistoryPoint(2022, 3.8),
            new HistoryPoint(2023, 4.1),
            new HistoryPoint(2024, 4.5),
            new HistoryPoint(2025, 4.2)
    );

    @Test
    void weightedBaseYield_weightsRecentSeasonsHigher() {
        double base = calculator.weightedBaseYield(WHEAT_HISTORY);
        // Recency-weighted mean ≈ 4.21, biased toward the latest seasons (4.5, 4.2).
        assertEquals(4.21, base, 0.01);
    }

    @Test
    void weatherFactor_isNeutralWhenNoData() {
        assertEquals(1.0, calculator.weatherFactor(null, null, null), 1e-9);
    }

    @Test
    void weatherFactor_isOneAtOptimum() {
        assertEquals(1.0, calculator.weatherFactor(18.0, 250.0, 4.0), 1e-9);
    }

    @Test
    void weatherFactor_droughtReducesYield() {
        // Half the optimal precipitation → factor below 1.
        double factor = calculator.weatherFactor(18.0, 125.0, 4.0);
        assertEquals(0.825, factor, 1e-3);
    }

    @Test
    void agroFactor_neutralWithoutInputs() {
        assertEquals(1.0, calculator.agroFactor(null, 0), 1e-9);
    }

    @Test
    void agroFactor_irrigationIncreasesYield() {
        // Fertilizer at norm (ratio 1 → no change) + 2 irrigations (+0.06).
        assertEquals(1.06, calculator.agroFactor(120.0, 2), 1e-9);
    }

    @Test
    void calculate_withoutContext_limitedByNutrientEqualsBase() {
        // Без метео/ФАР лимитирует питание (= базовая урожайность), прогноз ≈ база.
        Result result = calculator.calculate(
                new Inputs(WHEAT_HISTORY, null, null, null, null, 0, null, null, null));
        assertEquals(result.baseYield(), result.yieldValue(), 0.01);
        assertEquals("NUTRIENT", result.limitingFactor());
        assertFalse(result.weatherApplied());
        assertFalse(result.agroApplied());
    }

    @Test
    void calculate_lowPrecipitationLimitsByMoisture() {
        // Мало осадков → урожай ограничен влагой и ниже базовой; лимитирующий фактор — MOISTURE.
        Result result = calculator.calculate(
                new Inputs(WHEAT_HISTORY, 18.0, 100.0, 4.0, 120.0, 2, null, null, null));
        assertTrue(result.yieldValue() < result.baseYield());
        assertEquals("MOISTURE", result.limitingFactor());
        assertTrue(result.weatherApplied());
        assertTrue(result.agroApplied());
    }

    @Test
    void calculate_throwsWhenHistoryEmpty() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new Inputs(List.of(), null, null, null, null, 0, null, null, null)));
    }
}
