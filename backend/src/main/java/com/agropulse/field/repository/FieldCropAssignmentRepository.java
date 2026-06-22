package com.agropulse.field.repository;

import com.agropulse.field.model.FieldCropAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FieldCropAssignmentRepository extends JpaRepository<FieldCropAssignment, UUID> {

    Optional<FieldCropAssignment> findFirstByFieldIdAndCropIdOrderBySeasonYearDesc(UUID fieldId, UUID cropId);

    Optional<FieldCropAssignment> findFirstByFieldIdOrderBySeasonYearDesc(UUID fieldId);

    List<FieldCropAssignment> findByFieldId(UUID fieldId);
}
