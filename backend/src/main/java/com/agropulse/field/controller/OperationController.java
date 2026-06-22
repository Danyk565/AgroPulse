package com.agropulse.field.controller;

import com.agropulse.field.dto.OperationRequest;
import com.agropulse.field.dto.OperationResponse;
import com.agropulse.field.service.OperationService;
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
 * Агротехнические мероприятия по полю (spec FR-024).
 * {@code GET/POST /v1/fields/{fieldId}/operations}
 */
@RestController
@RequestMapping("/v1/fields/{fieldId}/operations")
public class OperationController {

    private final OperationService operationService;

    public OperationController(OperationService operationService) {
        this.operationService = operationService;
    }

    @GetMapping
    public ResponseEntity<List<OperationResponse>> history(
            @PathVariable UUID fieldId, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(operationService.getHistory(fieldId, userId));
    }

    @PostMapping
    public ResponseEntity<OperationResponse> create(
            @PathVariable UUID fieldId,
            @Valid @RequestBody OperationRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(operationService.create(fieldId, request, userId));
    }
}
