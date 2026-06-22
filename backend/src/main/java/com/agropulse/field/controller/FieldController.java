package com.agropulse.field.controller;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.dto.FieldRequest;
import com.agropulse.field.dto.FieldSummaryDto;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.FieldCropAssignment;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldCropAssignmentRepository;
import com.agropulse.field.repository.FieldRepository;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Поля агронома (spec FR-003, FR-020, FR-021).
 * Список + CRUD; агроном видит/правит только свои поля, администратор — все.
 */
@RestController
@RequestMapping("/v1/fields")
public class FieldController {

    private final FieldRepository fieldRepository;
    private final FieldCropAssignmentRepository assignmentRepository;
    private final CropRepository cropRepository;
    private final UserRepository userRepository;

    public FieldController(
            FieldRepository fieldRepository,
            FieldCropAssignmentRepository assignmentRepository,
            CropRepository cropRepository,
            UserRepository userRepository
    ) {
        this.fieldRepository = fieldRepository;
        this.assignmentRepository = assignmentRepository;
        this.cropRepository = cropRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<FieldSummaryDto>> listFields(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        User user = requireUser(userId);

        List<Field> fields = user.getRole() == User.Role.ADMIN
                ? fieldRepository.findAll()
                : fieldRepository.findByAssignedAgronomistId(userId);

        List<FieldSummaryDto> result = new ArrayList<>();
        for (Field field : fields) {
            if ("DELETED".equalsIgnoreCase(field.getStatus())) {
                continue;
            }
            result.add(toDto(field));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<FieldSummaryDto> create(@Valid @RequestBody FieldRequest req, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        requireUser(userId);

        Field field = new Field();
        apply(field, req);
        field.setStatus("ACTIVE");
        field.setAssignedAgronomistId(userId);
        Field saved = fieldRepository.save(field);
        assignCrop(saved, req.cropId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<FieldSummaryDto> update(
            @PathVariable UUID id, @Valid @RequestBody FieldRequest req, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        Field field = requireField(id);
        assertAccess(field, userId);
        apply(field, req);
        Field saved = fieldRepository.save(field);
        assignCrop(saved, req.cropId());
        return ResponseEntity.ok(toDto(saved));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable UUID id, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        Field field = requireField(id);
        assertAccess(field, userId);
        field.setStatus("DELETED");
        fieldRepository.save(field);
        return ResponseEntity.noContent().build();
    }

    // --- helpers ---

    private void apply(Field field, FieldRequest req) {
        field.setName(req.name());
        field.setLocationLabel(blankToNull(req.locationLabel()));
        field.setArea(req.area());
        field.setSoilType(blankToNull(req.soilType()));
        field.setLatitude(req.latitude());
        field.setLongitude(req.longitude());
        field.setNpkAvailable(blankToNull(req.npkAvailable()));
        field.setPlantingDensity(req.plantingDensity());
        field.setLeafArea(req.leafArea());
    }

    /**
     * Назначает культуру полю на текущий сезон. Если у поля уже есть назначение этого сезона —
     * меняет в нём культуру, иначе создаёт новое. {@code null} оставляет культуру без изменений.
     */
    private void assignCrop(Field field, UUID cropId) {
        if (cropId == null) {
            return;
        }
        if (cropRepository.findById(cropId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Культура не найдена");
        }
        int season = java.time.Year.now().getValue();
        FieldCropAssignment assignment = assignmentRepository
                .findFirstByFieldIdOrderBySeasonYearDesc(field.getId())
                .filter(a -> a.getSeasonYear() == season)
                .orElseGet(() -> {
                    FieldCropAssignment created = new FieldCropAssignment();
                    created.setId(UUID.randomUUID());
                    created.setFieldId(field.getId());
                    created.setSeasonYear(season);
                    created.setStartDate(java.time.LocalDate.now());
                    return created;
                });
        assignment.setCropId(cropId);
        assignmentRepository.save(assignment);
    }

    private FieldSummaryDto toDto(Field field) {
        FieldCropAssignment assignment = assignmentRepository
                .findFirstByFieldIdOrderBySeasonYearDesc(field.getId())
                .orElse(null);
        UUID cropId = assignment != null ? assignment.getCropId() : null;
        Integer season = assignment != null ? assignment.getSeasonYear() : null;
        String cropName = cropId != null
                ? cropRepository.findById(cropId).map(Crop::getName).orElse(null)
                : null;
        return new FieldSummaryDto(
                field.getId(), field.getName(), field.getLocationLabel(),
                field.getSoilType(), field.getLatitude(), field.getLongitude(),
                field.getArea(), cropId, cropName, season,
                field.getNpkAvailable(), field.getPlantingDensity(), field.getLeafArea());
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }

    private Field requireField(UUID id) {
        return fieldRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Поле не найдено"));
    }

    private void assertAccess(Field field, UUID userId) {
        User user = requireUser(userId);
        if (user.getRole() == User.Role.ADMIN) {
            return;
        }
        if (!userId.equals(field.getAssignedAgronomistId())) {
            throw new AccessDeniedException("Field is not assigned to current user");
        }
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
