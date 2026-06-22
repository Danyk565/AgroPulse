package com.agropulse.field.repository;

import com.agropulse.field.model.HistoricalYieldRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricalYieldRecordRepository extends JpaRepository<HistoricalYieldRecord, UUID> {

    List<HistoricalYieldRecord> findByFieldIdAndCropId(UUID fieldId, UUID cropId);
}
