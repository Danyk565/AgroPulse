package com.agropulse.forecast.controller;

import com.agropulse.forecast.dto.ForecastHistoryItem;
import com.agropulse.forecast.dto.ForecastRequest;
import com.agropulse.forecast.dto.ForecastResponse;
import com.agropulse.forecast.service.ForecastService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Прогнозы урожайности по полю (spec FR-010..FR-013, FR-029..FR-031).
 *
 * <ul>
 *   <li>{@code POST /v1/fields/{fieldId}/forecasts} — запустить расчёт прогноза;</li>
 *   <li>{@code GET  /v1/fields/{fieldId}/forecasts} — история прогнозов по полю.</li>
 * </ul>
 */
@RestController
@RequestMapping("/v1/fields/{fieldId}/forecasts")
public class ForecastController {

    private final ForecastService forecastService;

    public ForecastController(ForecastService forecastService) {
        this.forecastService = forecastService;
    }

    @PostMapping
    public ResponseEntity<ForecastResponse> createForecast(
            @PathVariable UUID fieldId,
            @Valid @RequestBody ForecastRequest request,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());
        ForecastResponse response = forecastService.createForecast(fieldId, request.cropId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ForecastHistoryItem>> getHistory(
            @PathVariable UUID fieldId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(forecastService.getHistory(fieldId, userId));
    }
}
