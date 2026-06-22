package com.agropulse.field.service;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.dto.ObservationRequest;
import com.agropulse.field.dto.ObservationResponse;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.Observation;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.field.repository.ObservationRepository;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Полевые наблюдения: ввод и история по полю (spec FR-005..FR-007). */
@Service
public class ObservationService {

    private final ObservationRepository observationRepository;
    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final UserRepository userRepository;

    public ObservationService(
            ObservationRepository observationRepository,
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            UserRepository userRepository
    ) {
        this.observationRepository = observationRepository;
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ObservationResponse create(UUID fieldId, ObservationRequest req, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);
        Crop crop = cropRepository.findById(req.cropId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));

        Observation observation = new Observation();
        observation.setFieldId(fieldId);
        observation.setCropId(req.cropId());
        observation.setObservedAt(parseObservedAt(req.observedAt()));
        observation.setGrowthStage(req.growthStage());
        observation.setPlantHeight(req.plantHeight());
        observation.setLeafCondition(req.leafCondition());
        observation.setSoilCondition(req.soilCondition());
        observation.setNotes(req.notes());
        observation.setCreatedByUserId(userId);

        Observation saved = observationRepository.save(observation);
        return toDto(saved, crop.getName());
    }

    @Transactional(readOnly = true)
    public List<ObservationResponse> getHistory(UUID fieldId, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);

        List<Observation> observations = observationRepository.findByFieldIdOrderByObservedAtDesc(fieldId);
        List<ObservationResponse> result = new ArrayList<>();
        for (Observation o : observations) {
            String cropName = cropRepository.findById(o.getCropId()).map(Crop::getName).orElse(null);
            result.add(toDto(o, cropName));
        }
        return result;
    }

    private Field requireField(UUID fieldId) {
        return fieldRepository.findById(fieldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Field not found"));
    }

    private void assertAccess(Field field, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        if (user.getRole() == User.Role.ADMIN) {
            return;
        }
        if (!userId.equals(field.getAssignedAgronomistId())) {
            throw new AccessDeniedException("Field is not assigned to current user");
        }
    }

    private Instant parseObservedAt(String value) {
        if (value == null || value.isBlank()) {
            return Instant.now();
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return Instant.now();
        }
    }

    private ObservationResponse toDto(Observation o, String cropName) {
        return new ObservationResponse(
                o.getId(), o.getFieldId(), o.getCropId(), cropName,
                o.getObservedAt(), o.getGrowthStage(), o.getPlantHeight(),
                o.getLeafCondition(), o.getSoilCondition(), o.getNotes());
    }
}
