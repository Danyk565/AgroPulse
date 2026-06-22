package com.agropulse.forecast.controller;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.forecast.domain.YieldForecast;
import com.agropulse.forecast.dto.LatestForecastDto;
import com.agropulse.forecast.repository.YieldForecastRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Последний прогноз пользователя для главного экрана: {@code GET /v1/forecasts/latest}. */
@RestController
public class LatestForecastController {

    private final UserRepository userRepository;
    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final YieldForecastRepository forecastRepository;

    public LatestForecastController(
            UserRepository userRepository,
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            YieldForecastRepository forecastRepository
    ) {
        this.userRepository = userRepository;
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.forecastRepository = forecastRepository;
    }

    @GetMapping("/v1/forecasts/latest")
    public ResponseEntity<LatestForecastDto> latest(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));

        List<Field> fields = user.getRole() == User.Role.ADMIN
                ? fieldRepository.findAll()
                : fieldRepository.findByAssignedAgronomistId(userId);
        List<UUID> fieldIds = fields.stream().map(Field::getId).toList();
        if (fieldIds.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        YieldForecast f = forecastRepository.findFirstByFieldIdInOrderByForecastDateDesc(fieldIds).orElse(null);
        if (f == null) {
            return ResponseEntity.noContent().build();
        }

        String fieldName = fieldRepository.findById(f.getFieldId()).map(Field::getName).orElse(null);
        String cropName = cropRepository.findById(f.getCropId()).map(Crop::getName).orElse(null);
        return ResponseEntity.ok(new LatestForecastDto(
                f.getFieldId(), fieldName, f.getCropId(), cropName,
                f.getYieldValue(), "т/га", f.getForecastDate()));
    }
}
