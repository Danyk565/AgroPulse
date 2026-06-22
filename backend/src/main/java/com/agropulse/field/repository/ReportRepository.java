package com.agropulse.field.repository;

import com.agropulse.field.model.Report;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    List<Report> findAllByOrderByGeneratedAtDesc();

    List<Report> findByFieldIdOrderByGeneratedAtDesc(UUID fieldId);
}
