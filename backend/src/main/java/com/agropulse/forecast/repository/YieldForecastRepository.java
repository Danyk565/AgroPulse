package com.agropulse.forecast.repository;

import com.agropulse.forecast.domain.YieldForecast;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface YieldForecastRepository extends JpaRepository<YieldForecast, UUID> {

    List<YieldForecast> findByFieldIdOrderByForecastDateDesc(UUID fieldId);

    Optional<YieldForecast> findFirstByFieldIdAndCropIdOrderByForecastDateDesc(UUID fieldId, UUID cropId);

    Optional<YieldForecast> findFirstByFieldIdInOrderByForecastDateDesc(Collection<UUID> fieldIds);
}
