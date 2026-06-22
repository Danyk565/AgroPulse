package com.agropulse.field.repository;

import com.agropulse.field.model.WeatherSnapshot;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherSnapshotRepository extends JpaRepository<WeatherSnapshot, UUID> {

    List<WeatherSnapshot> findByFieldId(UUID fieldId);
}
