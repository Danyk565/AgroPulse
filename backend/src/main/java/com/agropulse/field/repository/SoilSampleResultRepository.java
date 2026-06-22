package com.agropulse.field.repository;

import com.agropulse.field.model.SoilSampleResult;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilSampleResultRepository extends JpaRepository<SoilSampleResult, UUID> {

    List<SoilSampleResult> findBySoilSampleId(UUID soilSampleId);
}
