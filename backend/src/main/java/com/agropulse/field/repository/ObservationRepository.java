package com.agropulse.field.repository;

import com.agropulse.field.model.Observation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<Observation, UUID> {

    List<Observation> findByFieldIdOrderByObservedAtDesc(UUID fieldId);
}
