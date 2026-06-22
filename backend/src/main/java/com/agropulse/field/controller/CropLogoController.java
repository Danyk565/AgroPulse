package com.agropulse.field.controller;

import com.agropulse.field.model.Crop;
import com.agropulse.field.model.CropLogo;
import com.agropulse.field.repository.CropLogoRepository;
import com.agropulse.field.repository.CropRepository;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Отдаёт логотип культуры из таблицы {@code crop_logos} в виде картинки.
 * {@code GET /v1/crops/{cropId}/logo} — байты PNG для культуры (по её logo_code).
 */
@RestController
@RequestMapping("/v1/crops")
public class CropLogoController {

    private final CropRepository cropRepository;
    private final CropLogoRepository cropLogoRepository;

    public CropLogoController(CropRepository cropRepository, CropLogoRepository cropLogoRepository) {
        this.cropRepository = cropRepository;
        this.cropLogoRepository = cropLogoRepository;
    }

    @GetMapping("/{cropId}/logo")
    public ResponseEntity<byte[]> getCropLogo(@PathVariable UUID cropId) {
        Crop crop = cropRepository.findById(cropId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));
        if (crop.getLogoCode() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop has no logo");
        }
        CropLogo logo = cropLogoRepository.findByCropCode(crop.getLogoCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Logo not found"));

        MediaType mediaType = logo.getContentType() != null
                ? MediaType.parseMediaType(logo.getContentType())
                : MediaType.IMAGE_PNG;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(7)))
                .body(logo.getImage());
    }
}
