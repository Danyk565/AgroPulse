package com.agropulse.field.repository;

import com.agropulse.field.model.SoilSample;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilSampleRepository extends JpaRepository<SoilSample, UUID> {

    Optional<SoilSample> findFirstByFieldIdOrderBySampledAtDesc(UUID fieldId);
}
