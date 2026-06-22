package com.agropulse.field.service;

import com.agropulse.field.dto.OperationResponse;
import com.agropulse.field.dto.ReportContentDto;
import com.agropulse.field.dto.ReportContentDto.Row;
import com.agropulse.field.dto.ReportContentDto.Section;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.HistoricalYieldRecord;
import com.agropulse.field.model.Observation;
import com.agropulse.field.model.Report;
import com.agropulse.field.model.SoilSample;
import com.agropulse.field.model.SoilSampleResult;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.field.repository.HistoricalYieldRecordRepository;
import com.agropulse.field.repository.ObservationRepository;
import com.agropulse.field.repository.ReportRepository;
import com.agropulse.field.repository.SoilSampleRepository;
import com.agropulse.field.repository.SoilSampleResultRepository;
import com.agropulse.forecast.domain.YieldForecast;
import com.agropulse.forecast.repository.YieldForecastRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Готовит структурированное содержимое отчёта (секции «показатель — значение»).
 * Любые отсутствующие/битые значения (null, пусто, строки из одних «?») заменяются прочерком «—».
 */
@Service
public class ReportContentService {

    private static final String DASH = "—";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ReportRepository reportRepository;
    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final ObservationRepository observationRepository;
    private final HistoricalYieldRecordRepository historyRepository;
    private final YieldForecastRepository forecastRepository;
    private final OperationService operationService;
    private final SoilSampleRepository soilSampleRepository;
    private final SoilSampleResultRepository soilSampleResultRepository;
    private final com.agropulse.field.repository.FieldCropAssignmentRepository assignmentRepository;

    public ReportContentService(
            ReportRepository reportRepository,
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            ObservationRepository observationRepository,
            HistoricalYieldRecordRepository historyRepository,
            YieldForecastRepository forecastRepository,
            OperationService operationService,
            SoilSampleRepository soilSampleRepository,
            SoilSampleResultRepository soilSampleResultRepository,
            com.agropulse.field.repository.FieldCropAssignmentRepository assignmentRepository) {
        this.reportRepository = reportRepository;
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.observationRepository = observationRepository;
        this.historyRepository = historyRepository;
        this.forecastRepository = forecastRepository;
        this.operationService = operationService;
        this.soilSampleRepository = soilSampleRepository;
        this.soilSampleResultRepository = soilSampleResultRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public ReportContentDto build(UUID reportId, UUID userId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Отчёт не найден"));
        Field field = fieldRepository.findById(report.getFieldId()).orElse(null);
        Crop crop = cropRepository.findById(report.getCropId()).orElse(null);
        YieldForecast forecast = forecastRepository
                .findFirstByFieldIdAndCropIdOrderByForecastDateDesc(report.getFieldId(), report.getCropId())
                .orElse(null);
        List<HistoricalYieldRecord> history =
                historyRepository.findByFieldIdAndCropId(report.getFieldId(), report.getCropId());
        List<Observation> observations =
                observationRepository.findByFieldIdOrderByObservedAtDesc(report.getFieldId());
        List<OperationResponse> operations = safeOperations(report.getFieldId(), userId);
        double avgHistory = history.stream().mapToDouble(HistoricalYieldRecord::getYieldValue).average().orElse(0);

        List<Section> sections = new ArrayList<>();

        List<Row> general = new ArrayList<>();
        general.add(new Row("Дата формирования", fmtInstant(report.getGeneratedAt())));
        general.add(new Row("Поле", clean(field != null ? field.getName() : null)));
        general.add(new Row("Культура", clean(crop != null ? crop.getName() : null)));
        general.add(new Row("Сорт", clean(crop != null ? crop.getVariety() : null)));
        general.add(new Row("Площадь, га", field != null && field.getArea() > 0 ? num(field.getArea()) : DASH));
        general.add(new Row("Расположение", clean(field != null ? field.getLocationLabel() : null)));
        general.add(new Row("Тип почвы", clean(field != null ? field.getSoilType() : null)));
        general.add(new Row("Координаты", coords(field)));

        com.agropulse.field.model.FieldCropAssignment assignment = assignmentRepository
                .findFirstByFieldIdAndCropIdOrderBySeasonYearDesc(report.getFieldId(), report.getCropId())
                .orElse(null);
        java.time.LocalDate sowing = assignment != null ? assignment.getStartDate() : null;
        general.add(new Row("Дата посева", sowing != null ? sowing.format(DATE) : DASH));
        general.add(new Row("Примерная дата сбора урожая",
                sowing != null ? sowing.plusDays(vegetationDays(crop)).format(DATE) : DASH));
        sections.add(new Section("Общие сведения", general));

        List<Row> forecastRows = new ArrayList<>();
        forecastRows.add(new Row("Прогнозируемая урожайность, т/га",
                forecast != null ? num(forecast.getYieldValue()) : DASH));
        forecastRows.add(new Row("Дата расчёта",
                forecast != null ? fmtInstant(forecast.getForecastDate()) : DASH));
        forecastRows.add(new Row("Средняя историческая урожайность, т/га",
                avgHistory > 0 ? num(avgHistory) : DASH));
        forecastRows.add(new Row("Уровень риска", riskLabel(report.getRiskLevel())));
        sections.add(new Section("Прогноз урожайности", forecastRows));

        sections.add(new Section("Почва и агрохимия", soilRows(report.getFieldId(), field)));

        List<Row> historyRows = new ArrayList<>();
        history.stream()
                .sorted(Comparator.comparingInt(HistoricalYieldRecord::getSeasonYear).reversed())
                .forEach(h -> historyRows.add(new Row(h.getSeasonYear() + " год", num(h.getYieldValue()) + " т/га")));
        if (historyRows.isEmpty()) {
            historyRows.add(new Row("Записей нет", DASH));
        }
        sections.add(new Section("Историческая урожайность", historyRows));

        List<Row> obsRows = new ArrayList<>();
        for (Observation o : observations) {
            obsRows.add(new Row(fmtInstant(o.getObservedAt()), observationValue(o)));
        }
        if (obsRows.isEmpty()) {
            obsRows.add(new Row("Записей нет", DASH));
        }
        sections.add(new Section("Наблюдения (прогресс роста)", obsRows));

        List<Row> opRows = new ArrayList<>();
        for (OperationResponse op : operations) {
            opRows.add(new Row(
                    op.operationDate() != null ? op.operationDate().format(DATE) : DASH,
                    operationValue(op)));
        }
        if (opRows.isEmpty()) {
            opRows.add(new Row("Записей нет", DASH));
        }
        sections.add(new Section("Агрооперации", opRows));

        return new ReportContentDto(
                clean(field != null ? field.getName() : null),
                clean(crop != null ? crop.getName() : null),
                fmtInstant(report.getGeneratedAt()),
                riskLabel(report.getRiskLevel()),
                sections);
    }

    /** Секция почвы: тип почвы + результаты последнего агрохиманализа. */
    private List<Row> soilRows(UUID fieldId, Field field) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row("Тип почвы", clean(field != null ? field.getSoilType() : null)));

        SoilSample sample = soilSampleRepository.findFirstByFieldIdOrderBySampledAtDesc(fieldId).orElse(null);
        if (sample != null) {
            rows.add(new Row("Дата отбора пробы",
                    sample.getSampledAt() != null ? sample.getSampledAt().format(DATE) : DASH));
            for (SoilSampleResult r : soilSampleResultRepository.findBySoilSampleId(sample.getId())) {
                String unit = r.getUnit() == null || r.getUnit().isBlank() ? "" : " " + r.getUnit();
                rows.add(new Row(indicatorLabel(r.getIndicatorCode()), num(r.getValue()) + unit));
            }
        }
        return rows;
    }

    /** Ориентировочный период вегетации (сут) для оценки даты сбора урожая. */
    private long vegetationDays(Crop crop) {
        String n = crop == null || crop.getName() == null ? "" : crop.getName().toLowerCase();
        if (n.contains("пшениц")) {
            return 300;   // озимая: посев осенью — уборка следующим летом
        }
        if (n.contains("кукуруз")) {
            return 150;
        }
        if (n.contains("подсолн")) {
            return 120;
        }
        return 140;
    }

    private String indicatorLabel(String code) {
        if (code == null) {
            return DASH;
        }
        return switch (code.toLowerCase()) {
            case "ph" -> "pH (кислотность)";
            case "humus" -> "Гумус";
            case "nitrogen", "n" -> "Азот (N)";
            case "phosphorus", "p" -> "Фосфор (P)";
            case "potassium", "k" -> "Калий (K)";
            case "moisture" -> "Влажность почвы";
            default -> code;
        };
    }

    private String observationValue(Observation o) {
        List<String> parts = new ArrayList<>();
        String stage = clean(o.getGrowthStage());
        if (!DASH.equals(stage)) {
            parts.add(stage);
        }
        if (o.getPlantHeight() != null) {
            parts.add("высота " + num(o.getPlantHeight()) + " см");
        }
        String cond = clean(o.getLeafCondition());
        if (!DASH.equals(cond)) {
            parts.add(cond);
        }
        return parts.isEmpty() ? DASH : String.join(" · ", parts);
    }

    private String operationValue(OperationResponse op) {
        List<String> parts = new ArrayList<>();
        String type = operationType(op.operationType());
        if (!DASH.equals(type)) {
            parts.add(type);
        }
        String product = clean(op.productName());
        if (!DASH.equals(product)) {
            parts.add(product);
        }
        if (op.dose() != null) {
            String unit = clean(op.doseUnit());
            parts.add(num(op.dose()) + (DASH.equals(unit) ? "" : " " + unit));
        }
        return parts.isEmpty() ? DASH : String.join(" · ", parts);
    }

    /** Русское название типа агрооперации (enum → текст). */
    private String operationType(String type) {
        if (type == null || type.isBlank()) {
            return DASH;
        }
        return switch (type.toUpperCase()) {
            case "FERTILIZER", "FERTILIZING" -> "Подкормка";
            case "IRRIGATION", "WATERING" -> "Орошение";
            case "SPRAYING", "TREATMENT", "PESTICIDE" -> "Обработка";
            case "SOWING", "SEEDING" -> "Посев";
            case "HARVEST", "HARVESTING" -> "Уборка";
            case "MONITORING", "SCOUTING" -> "Мониторинг";
            case "TILLAGE", "CULTIVATION" -> "Обработка почвы";
            default -> clean(type);
        };
    }

    private List<OperationResponse> safeOperations(UUID fieldId, UUID userId) {
        try {
            return operationService.getHistory(fieldId, userId);
        } catch (Exception e) {
            return List.of();
        }
    }

    /** null / пусто / содержит «?» (битая кодировка) / без букв и цифр → прочерк. */
    private String clean(String s) {
        if (s == null || s.isBlank() || s.contains("?") || s.chars().noneMatch(Character::isLetterOrDigit)) {
            return DASH;
        }
        return s.trim();
    }

    private String coords(Field f) {
        if (f == null || f.getLatitude() == null || f.getLongitude() == null) {
            return DASH;
        }
        return String.format("%.4f, %.4f", f.getLatitude(), f.getLongitude());
    }

    private String num(double v) {
        return String.format("%.2f", v).replace('.', ',');
    }

    private String fmtInstant(Instant t) {
        return t == null ? DASH : LocalDate.ofInstant(t, ZoneId.systemDefault()).format(DATE);
    }

    private String riskLabel(String risk) {
        if (risk == null) {
            return DASH;
        }
        return switch (risk) {
            case "LOW" -> "низкий";
            case "HIGH" -> "высокий";
            case "MEDIUM" -> "средний";
            default -> risk;
        };
    }
}
