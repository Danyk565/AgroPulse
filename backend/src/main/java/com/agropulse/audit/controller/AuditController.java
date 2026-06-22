package com.agropulse.audit.controller;

import com.agropulse.admin.AdminAccess;
import com.agropulse.audit.dto.AuditRecordDto;
import com.agropulse.audit.model.AuditRecord;
import com.agropulse.audit.repository.AuditRecordRepository;
import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Журнал аудита (только администратор; spec FR-035). */
@RestController
@RequestMapping("/v1/admin/audit")
public class AuditController {

    private final AuditRecordRepository auditRepository;
    private final UserRepository userRepository;
    private final AdminAccess adminAccess;

    public AuditController(AuditRecordRepository auditRepository, UserRepository userRepository, AdminAccess adminAccess) {
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
        this.adminAccess = adminAccess;
    }

    @GetMapping
    public ResponseEntity<List<AuditRecordDto>> list(
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String result,
            Authentication auth
    ) {
        adminAccess.requireAdmin(auth);

        Map<UUID, String> labels = new HashMap<>();
        for (User u : userRepository.findAll()) {
            labels.put(u.getId(), u.getFullName() != null ? u.getFullName() : u.getLogin());
        }

        List<AuditRecordDto> items = auditRepository.findTop200ByOrderByOccurredAtDesc().stream()
                .filter(r -> actionType == null || actionType.equalsIgnoreCase(r.getActionType()))
                .filter(r -> userId == null || userId.equals(r.getUserId()))
                .filter(r -> result == null || result.equalsIgnoreCase(r.getResult()))
                .map(r -> toDto(r, labels))
                .toList();
        return ResponseEntity.ok(items);
    }

    private AuditRecordDto toDto(AuditRecord r, Map<UUID, String> labels) {
        String label = r.getUserId() != null ? labels.getOrDefault(r.getUserId(), "—") : "—";
        return new AuditRecordDto(
                r.getId(), r.getUserId(), label, r.getActionType(),
                r.getEntityType(), r.getEntityId(), r.getOccurredAt(), r.getResult());
    }
}
