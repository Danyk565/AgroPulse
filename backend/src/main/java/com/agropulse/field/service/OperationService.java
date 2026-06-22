package com.agropulse.field.service;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.dto.OperationRequest;
import com.agropulse.field.dto.OperationResponse;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.FieldCropAssignment;
import com.agropulse.field.model.FieldOperation;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldCropAssignmentRepository;
import com.agropulse.field.repository.FieldOperationRepository;
import com.agropulse.field.repository.FieldRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Ввод и история агротехнических мероприятий по полю (spec FR-024, ВКР «Ввести агрономические данные»). */
@Service
public class OperationService {

    private final FieldOperationRepository operationRepository;
    private final FieldCropAssignmentRepository assignmentRepository;
    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final UserRepository userRepository;

    public OperationService(
            FieldOperationRepository operationRepository,
            FieldCropAssignmentRepository assignmentRepository,
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            UserRepository userRepository
    ) {
        this.operationRepository = operationRepository;
        this.assignmentRepository = assignmentRepository;
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OperationResponse create(UUID fieldId, OperationRequest req, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);

        FieldCropAssignment assignment = assignmentRepository
                .findFirstByFieldIdAndCropIdOrderBySeasonYearDesc(fieldId, req.cropId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Для поля и культуры нет привязки сезона"));

        FieldOperation op = new FieldOperation();
        op.setFieldCropAssignmentId(assignment.getId());
        op.setOperationType(req.operationType());
        op.setOperationDate(parseDate(req.operationDate()));
        op.setProductName(req.productName());
        op.setDose(req.dose());
        op.setDoseUnit(req.doseUnit());
        op.setMethod(req.method());
        op.setNotes(req.notes());
        op.setCreatedByUserId(userId);

        FieldOperation saved = operationRepository.save(op);
        String cropName = cropRepository.findById(req.cropId()).map(Crop::getName).orElse(null);
        return toDto(saved, req.cropId(), cropName);
    }

    @Transactional(readOnly = true)
    public List<OperationResponse> getHistory(UUID fieldId, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);

        List<FieldCropAssignment> assignments = assignmentRepository.findByFieldId(fieldId);
        if (assignments.isEmpty()) {
            return List.of();
        }
        Map<UUID, UUID> assignmentToCrop = new HashMap<>();
        List<UUID> assignmentIds = new ArrayList<>();
        for (FieldCropAssignment a : assignments) {
            assignmentIds.add(a.getId());
            assignmentToCrop.put(a.getId(), a.getCropId());
        }

        Map<UUID, String> cropNames = new HashMap<>();
        List<OperationResponse> result = new ArrayList<>();
        for (FieldOperation op : operationRepository.findByFieldCropAssignmentIdInOrderByOperationDateDesc(assignmentIds)) {
            UUID cropId = assignmentToCrop.get(op.getFieldCropAssignmentId());
            String cropName = cropId == null ? null : cropNames.computeIfAbsent(cropId,
                    id -> cropRepository.findById(id).map(Crop::getName).orElse(null));
            result.add(toDto(op, cropId, cropName));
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

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(value.substring(0, Math.min(10, value.length())));
        } catch (DateTimeParseException e) {
            return LocalDate.now();
        }
    }

    private OperationResponse toDto(FieldOperation op, UUID cropId, String cropName) {
        return new OperationResponse(
                op.getId(), cropId, cropName, op.getOperationType(), op.getOperationDate(),
                op.getProductName(), op.getDose(), op.getDoseUnit(), op.getMethod(), op.getNotes());
    }
}
