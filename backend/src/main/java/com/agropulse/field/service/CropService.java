package com.agropulse.field.service;

import com.agropulse.field.dto.CropDto;
import com.agropulse.field.dto.CropRequest;
import com.agropulse.field.model.Crop;
import com.agropulse.field.repository.CropRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Справочник культур: CRUD (spec FR-022, ВКР «Управлять культурами»). */
@Service
public class CropService {

    private final CropRepository cropRepository;

    public CropService(CropRepository cropRepository) {
        this.cropRepository = cropRepository;
    }

    @Transactional(readOnly = true)
    public List<CropDto> list() {
        return cropRepository.findAll().stream()
                .filter(c -> !"DELETED".equalsIgnoreCase(c.getStatus()))
                .map(CropService::toDto)
                .toList();
    }

    @Transactional
    public CropDto create(CropRequest req) {
        Crop crop = new Crop();
        apply(crop, req);
        crop.setStatus("ACTIVE");
        return toDto(cropRepository.save(crop));
    }

    @Transactional
    public CropDto update(UUID id, CropRequest req) {
        Crop crop = require(id);
        apply(crop, req);
        return toDto(cropRepository.save(crop));
    }

    @Transactional
    public void delete(UUID id) {
        Crop crop = require(id);
        crop.setStatus("DELETED");
        cropRepository.save(crop);
    }

    private void apply(Crop crop, CropRequest req) {
        crop.setName(req.name());
        crop.setVariety(blankToNull(req.variety()));
        crop.setSeasonality(blankToNull(req.seasonality()));
        crop.setLogoCode(blankToNull(req.logoCode()));
    }

    private Crop require(UUID id) {
        return cropRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Культура не найдена"));
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static CropDto toDto(Crop c) {
        return new CropDto(c.getId(), c.getName(), c.getVariety(), c.getSeasonality(), c.getLogoCode(), c.getStatus());
    }
}
