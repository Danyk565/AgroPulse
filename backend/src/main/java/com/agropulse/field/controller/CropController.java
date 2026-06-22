package com.agropulse.field.controller;

import com.agropulse.field.dto.CropDto;
import com.agropulse.field.dto.CropRequest;
import com.agropulse.field.service.CropService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Справочник культур (spec FR-022). Доступен авторизованным пользователям. */
@RestController
@RequestMapping("/v1/crops")
public class CropController {

    private final CropService cropService;

    public CropController(CropService cropService) {
        this.cropService = cropService;
    }

    @GetMapping
    public ResponseEntity<List<CropDto>> list() {
        return ResponseEntity.ok(cropService.list());
    }

    @PostMapping
    public ResponseEntity<CropDto> create(@Valid @RequestBody CropRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cropService.create(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CropDto> update(@PathVariable UUID id, @Valid @RequestBody CropRequest request) {
        return ResponseEntity.ok(cropService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        cropService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
