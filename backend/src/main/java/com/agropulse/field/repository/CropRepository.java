package com.agropulse.field.repository;

import com.agropulse.field.model.Crop;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropRepository extends JpaRepository<Crop, UUID> {
}
