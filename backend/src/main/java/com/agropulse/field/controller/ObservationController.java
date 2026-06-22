package com.agropulse.field.controller;

import com.agropulse.field.dto.ObservationRequest;
import com.agropulse.field.dto.ObservationResponse;
import com.agropulse.field.service.ObservationService;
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
 * Полевые наблюдения по полю (spec FR-005..FR-007).
 * {@code GET/POST /v1/fields/{fieldId}/observations}
 */
@RestController
@RequestMapping("/v1/fields/{fieldId}/observations")
public class ObservationController {

    private final ObservationService observationService;

    public ObservationController(ObservationService observationService) {
        this.observationService = observationService;
    }

    @GetMapping
    public ResponseEntity<List<ObservationResponse>> history(
            @PathVariable UUID fieldId, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(observationService.getHistory(fieldId, userId));
    }

    @PostMapping
    public ResponseEntity<ObservationResponse> create(
            @PathVariable UUID fieldId,
            @Valid @RequestBody ObservationRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        ObservationResponse response = observationService.create(fieldId, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
