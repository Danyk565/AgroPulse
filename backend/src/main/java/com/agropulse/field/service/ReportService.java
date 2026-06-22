package com.agropulse.field.service;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.dto.ReportResponse;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.HistoricalYieldRecord;
import com.agropulse.field.model.Observation;
import com.agropulse.field.model.Report;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.field.repository.HistoricalYieldRecordRepository;
import com.agropulse.field.repository.ObservationRepository;
import com.agropulse.field.repository.ReportRepository;
import com.agropulse.forecast.domain.YieldForecast;
import com.agropulse.forecast.repository.YieldForecastRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Формирование отчётов о состоянии поля и прогнозе (spec FR-014, FR-032). */
@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final ObservationRepository observationRepository;
    private final HistoricalYieldRecordRepository historyRepository;
    private final YieldForecastRepository forecastRepository;
    private final UserRepository userRepository;

    public ReportService(
            ReportRepository reportRepository,
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            ObservationRepository observationRepository,
            HistoricalYieldRecordRepository historyRepository,
            YieldForecastRepository forecastRepository,
            UserRepository userRepository
    ) {
        this.reportRepository = reportRepository;
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.observationRepository = observationRepository;
        this.historyRepository = historyRepository;
        this.forecastRepository = forecastRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReportResponse generate(UUID fieldId, UUID cropId, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);
        Crop crop = cropRepository.findById(cropId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));

        YieldForecast forecast = forecastRepository
                .findFirstByFieldIdAndCropIdOrderByForecastDateDesc(fieldId, cropId).orElse(null);

        List<Observation> observations = observationRepository.findByFieldIdOrderByObservedAtDesc(fieldId);
        List<HistoricalYieldRecord> history = historyRepository.findByFieldIdAndCropId(fieldId, cropId);
        double avgHistory = history.stream().mapToDouble(HistoricalYieldRecord::getYieldValue).average().orElse(0);

        String risk = riskLevel(forecast, avgHistory);
        String summary = buildSummary(field, crop, forecast, observations, avgHistory, risk);

        Report report = new Report();
        report.setFieldId(fieldId);
        report.setCropId(cropId);
        report.setForecastId(forecast != null ? forecast.getId() : null);
        report.setGeneratedAt(Instant.now());
        report.setRiskLevel(risk);
        report.setSummary(summary);
        Report saved = reportRepository.save(report);

        return toDto(saved, field.getName(), crop.getName());
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> listForUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        boolean admin = user.getRole() == User.Role.ADMIN;

        List<ReportResponse> result = new ArrayList<>();
        for (Report r : reportRepository.findAllByOrderByGeneratedAtDesc()) {
            Field field = fieldRepository.findById(r.getFieldId()).orElse(null);
            if (field == null) {
                continue;
            }
            if (!admin && !userId.equals(field.getAssignedAgronomistId())) {
                continue;
            }
            String cropName = cropRepository.findById(r.getCropId()).map(Crop::getName).orElse(null);
            result.add(toDto(r, field.getName(), cropName));
        }
        return result;
    }

    private Field requireField(UUID fieldId) {
        return fieldRepository.findById(fieldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Field not found"));
    }

    private void assertAccess(Field field, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        if (user.getRole() == User.Role.ADMIN) {
            return;
        }
        if (!userId.equals(field.getAssignedAgronomistId())) {
            throw new AccessDeniedException("Field is not assigned to current user");
        }
    }

    private String riskLevel(YieldForecast forecast, double avgHistory) {
        if (forecast == null || avgHistory <= 0) {
            return "MEDIUM";
        }
        double ratio = forecast.getYieldValue() / avgHistory;
        if (ratio >= 1.0) {
            return "LOW";
        }
        return ratio >= 0.85 ? "MEDIUM" : "HIGH";
    }

    private String buildSummary(Field field, Crop crop, YieldForecast forecast,
                                List<Observation> observations, double avgHistory, String risk) {
        StringBuilder sb = new StringBuilder();
        sb.append("Поле «").append(field.getName()).append("», культура «").append(crop.getName()).append("».\n");
        if (forecast != null) {
            sb.append(String.format("Прогнозируемая урожайность: %.2f т/га.%n", forecast.getYieldValue()));
        } else {
            sb.append("Прогноз урожайности ещё не рассчитан.\n");
        }
        if (avgHistory > 0) {
            sb.append(String.format("Средняя историческая урожайность: %.2f т/га.%n", avgHistory));
        }
        if (!observations.isEmpty()) {
            Observation last = observations.get(0);
            sb.append("Наблюдений за период: ").append(observations.size())
                    .append("; последняя фаза: ").append(last.getGrowthStage()).append(".\n");
        } else {
            sb.append("Наблюдений по полю пока нет.\n");
        }
        sb.append("Уровень риска: ").append(riskLabel(risk)).append(".");
        return sb.toString();
    }

    private String riskLabel(String risk) {
        return switch (risk) {
            case "LOW" -> "низкий";
            case "HIGH" -> "высокий";
            default -> "средний";
        };
    }

    private ReportResponse toDto(Report r, String fieldName, String cropName) {
        return new ReportResponse(
                r.getId(), r.getFieldId(), fieldName, r.getCropId(), cropName,
                r.getGeneratedAt(), r.getRiskLevel(), r.getSummary());
    }
}
