package com.agropulse.field.controller;

import com.agropulse.field.dto.ReportContentDto;
import com.agropulse.field.dto.ReportRequest;
import com.agropulse.field.dto.ReportResponse;
import com.agropulse.field.service.ReportContentService;
import com.agropulse.field.service.ReportExcelService;
import com.agropulse.field.service.ReportService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Отчёты (spec FR-014, FR-032).
 * {@code POST /v1/fields/{fieldId}/reports} — сформировать отчёт по полю и культуре;
 * {@code GET /v1/reports} — все отчёты по доступным пользователю полям.
 */
@RestController
public class ReportController {

    private final ReportService reportService;
    private final ReportExcelService reportExcelService;
    private final ReportContentService reportContentService;

    public ReportController(ReportService reportService, ReportExcelService reportExcelService,
                            ReportContentService reportContentService) {
        this.reportService = reportService;
        this.reportExcelService = reportExcelService;
        this.reportContentService = reportContentService;
    }

    @PostMapping("/v1/fields/{fieldId}/reports")
    public ResponseEntity<ReportResponse> generate(
            @PathVariable UUID fieldId,
            @Valid @RequestBody ReportRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        ReportResponse response = reportService.generate(fieldId, request.cropId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/v1/reports/{id}/content")
    public ReportContentDto content(@PathVariable UUID id, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return reportContentService.build(id, userId);
    }

    @GetMapping("/v1/reports/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable UUID id, Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        byte[] xlsx = reportExcelService.export(id, userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report-" + id + ".xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }

    @GetMapping("/v1/reports")
    public ResponseEntity<List<ReportResponse>> list(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(reportService.listForUser(userId));
    }
}
