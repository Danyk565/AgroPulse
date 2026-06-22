package com.agropulse.audit.repository;

import com.agropulse.audit.model.AuditRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRecordRepository extends JpaRepository<AuditRecord, UUID> {

    List<AuditRecord> findTop200ByOrderByOccurredAtDesc();
}
