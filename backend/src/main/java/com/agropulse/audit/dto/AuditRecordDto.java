package com.agropulse.audit.dto;

import java.time.Instant;
import java.util.UUID;

/** Запись журнала аудита для отображения администратору. */
public record AuditRecordDto(
        UUID id,
        UUID userId,
        String userLabel,
        String actionType,
        String entityType,
        UUID entityId,
        Instant occurredAt,
        String result
) {
}
