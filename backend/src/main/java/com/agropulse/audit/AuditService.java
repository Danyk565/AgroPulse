package com.agropulse.audit;

import com.agropulse.audit.model.AuditRecord;
import com.agropulse.audit.repository.AuditRecordRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Запись событий в журнал аудита (spec FR-015, FR-035). */
@Service
public class AuditService {

    public static final String RESULT_SUCCESS = "SUCCESS";
    public static final String RESULT_FAILURE = "FAILURE";

    private final AuditRecordRepository repository;

    public AuditService(AuditRecordRepository repository) {
        this.repository = repository;
    }

    /**
     * Пишет запись аудита в отдельной транзакции, чтобы событие сохранялось
     * даже если основная операция завершится откатом.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID userId, String actionType, String entityType, UUID entityId, String result) {
        AuditRecord record = new AuditRecord();
        record.setUserId(userId);
        record.setActionType(actionType);
        record.setEntityType(entityType);
        record.setEntityId(entityId);
        record.setOccurredAt(Instant.now());
        record.setResult(result);
        repository.save(record);
    }
}
