package com.agropulse.field.repository;

import com.agropulse.field.model.FieldOperation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FieldOperationRepository extends JpaRepository<FieldOperation, UUID> {

    List<FieldOperation> findByFieldCropAssignmentId(UUID fieldCropAssignmentId);

    List<FieldOperation> findByFieldCropAssignmentIdInOrderByOperationDateDesc(List<UUID> assignmentIds);
}
