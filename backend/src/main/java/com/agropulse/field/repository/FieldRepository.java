package com.agropulse.field.repository;

import com.agropulse.field.model.Field;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FieldRepository extends JpaRepository<Field, UUID> {

    List<Field> findByAssignedAgronomistId(UUID assignedAgronomistId);
}
