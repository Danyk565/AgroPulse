package com.agropulse.forecast.service;

import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import com.agropulse.field.model.Crop;
import com.agropulse.field.model.Field;
import com.agropulse.field.model.FieldCropAssignment;
import com.agropulse.field.model.FieldOperation;
import com.agropulse.field.model.HistoricalYieldRecord;
import com.agropulse.field.model.WeatherSnapshot;
import com.agropulse.field.repository.CropRepository;
import com.agropulse.field.repository.FieldCropAssignmentRepository;
import com.agropulse.field.repository.FieldOperationRepository;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.field.repository.HistoricalYieldRecordRepository;
import com.agropulse.field.repository.WeatherSnapshotRepository;
import com.agropulse.forecast.domain.YieldForecast;
import com.agropulse.forecast.dto.ForecastHistoryItem;
import com.agropulse.forecast.dto.ForecastResponse;
import com.agropulse.forecast.exception.ForecastDataIncompleteException;
import com.agropulse.forecast.repository.YieldForecastRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Координирует расчёт прогноза урожайности: собирает данные из репозиториев,
 * применяет прозрачную формулу {@link ForecastCalculator} и сохраняет результат.
 */
@Service
public class ForecastService {

    private static final String UNIT = "т/га";
    private static final String MODEL_VERSION = "kayumov-limited-yield-v2";
    /** Длительность вегетационного периода, сут (для оценки сезонного прихода ФАР). */
    private static final int VEGETATION_DAYS = 140;
    /** Широта по умолчанию (Курская обл.), если у поля нет координат. */
    private static final double DEFAULT_LAT = 51.7373;

    private final FieldRepository fieldRepository;
    private final CropRepository cropRepository;
    private final FieldCropAssignmentRepository assignmentRepository;
    private final HistoricalYieldRecordRepository historyRepository;
    private final WeatherSnapshotRepository weatherRepository;
    private final FieldOperationRepository operationRepository;
    private final YieldForecastRepository forecastRepository;
    private final UserRepository userRepository;
    private final ForecastCalculator calculator;
    private final com.agropulse.weather.RadiationService radiationService;

    public ForecastService(
            FieldRepository fieldRepository,
            CropRepository cropRepository,
            FieldCropAssignmentRepository assignmentRepository,
            HistoricalYieldRecordRepository historyRepository,
            WeatherSnapshotRepository weatherRepository,
            FieldOperationRepository operationRepository,
            YieldForecastRepository forecastRepository,
            UserRepository userRepository,
            ForecastCalculator calculator,
            com.agropulse.weather.RadiationService radiationService
    ) {
        this.fieldRepository = fieldRepository;
        this.cropRepository = cropRepository;
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.weatherRepository = weatherRepository;
        this.operationRepository = operationRepository;
        this.forecastRepository = forecastRepository;
        this.userRepository = userRepository;
        this.calculator = calculator;
        this.radiationService = radiationService;
    }

    /** Сезонный приход ФАР, МДж/м² (дневной ФАР × дни вегетации × коэф. усреднения сезона). */
    private double seasonalFar(Field field) {
        double lat = field.getLatitude() != null && Math.abs(field.getLatitude()) <= 90
                ? field.getLatitude() : DEFAULT_LAT;
        int doy = java.time.LocalDate.now().getDayOfYear();
        double daily = radiationService.dailyFar(lat, doy, null);
        return daily * VEGETATION_DAYS * 0.7;
    }

    /** Коэффициенты культуры по её названию (Каюмов). */
    private ForecastCalculator.CropParams cropParams(String name) {
        String n = name == null ? "" : name.toLowerCase();
        if (n.contains("подсолн")) {
            return new ForecastCalculator.CropParams(2.2, 5800, 550, 0.30, 10);
        }
        if (n.contains("кукуруз")) {
            return new ForecastCalculator.CropParams(2.5, 4600, 350, 0.45, 14);
        }
        if (n.contains("пшениц")) {
            return new ForecastCalculator.CropParams(2.0, 4500, 450, 0.45, 14);
        }
        return ForecastCalculator.CropParams.defaults();
    }

    @Transactional
    public ForecastResponse createForecast(UUID fieldId, UUID cropId, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);
        Crop crop = cropRepository.findById(cropId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));

        // Обязательный источник — историческая урожайность. Без неё прогноз невозможен (FR-011).
        List<HistoricalYieldRecord> history = historyRepository.findByFieldIdAndCropId(fieldId, cropId);
        if (history.isEmpty()) {
            throw new ForecastDataIncompleteException(List.of("historical_yield"));
        }

        List<ForecastCalculator.HistoryPoint> points = new ArrayList<>();
        for (HistoricalYieldRecord r : history) {
            points.add(new ForecastCalculator.HistoryPoint(r.getSeasonYear(), r.getYieldValue()));
        }

        WeatherAggregate weather = aggregateWeather(fieldId);
        AgroAggregate agro = aggregateAgronomy(fieldId, cropId);

        ForecastCalculator.Result result = calculator.calculate(new ForecastCalculator.Inputs(
                points,
                weather.avgTemp(),
                weather.totalPrecip(),
                weather.avgWind(),
                agro.fertilizerKgHa(),
                agro.irrigations(),
                seasonalFar(field),
                null,
                cropParams(crop.getName())
        ));

        YieldForecast saved = persist(fieldId, cropId, userId, result, weather, agro, points);

        return new ForecastResponse(
                saved.getId(),
                fieldId,
                cropId,
                crop.getName(),
                result.yieldValue(),
                UNIT,
                saved.getForecastDate(),
                MODEL_VERSION,
                saved.getStatus(),
                new ForecastResponse.ForecastBreakdown(
                        result.baseYield(),
                        result.radiationLimited(),
                        result.moistureLimited(),
                        result.nutrientLimited(),
                        result.limitingFactor(),
                        result.weatherFactor(),
                        result.agroFactor(),
                        result.weatherApplied(),
                        result.agroApplied()
                ),
                retrospectiveMetrics(points)
        );
    }

    @Transactional(readOnly = true)
    public List<ForecastHistoryItem> getHistory(UUID fieldId, UUID userId) {
        Field field = requireField(fieldId);
        assertAccess(field, userId);

        Map<UUID, String> cropNames = new LinkedHashMap<>();
        List<ForecastHistoryItem> items = new ArrayList<>();
        for (YieldForecast f : forecastRepository.findByFieldIdOrderByForecastDateDesc(fieldId)) {
            String cropName = cropNames.computeIfAbsent(f.getCropId(),
                    id -> cropRepository.findById(id).map(Crop::getName).orElse(null));
            items.add(new ForecastHistoryItem(
                    f.getId(), f.getCropId(), cropName, f.getYieldValue(), UNIT,
                    f.getForecastDate(), f.getModelVersion(), f.getStatus()));
        }
        return items;
    }

    // --- helpers ---------------------------------------------------------

    private Field requireField(UUID fieldId) {
        return fieldRepository.findById(fieldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Field not found"));
    }

    /** Агроном видит только свои поля; администратору доступны все (spec FR-020). */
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

    private WeatherAggregate aggregateWeather(UUID fieldId) {
        List<WeatherSnapshot> snapshots = weatherRepository.findByFieldId(fieldId);
        if (snapshots.isEmpty()) {
            return new WeatherAggregate(null, null, null);
        }
        double tempSum = 0, windSum = 0, precipSum = 0;
        int tempN = 0, windN = 0;
        for (WeatherSnapshot s : snapshots) {
            if (s.getTemperature() != null) {
                tempSum += s.getTemperature();
                tempN++;
            }
            if (s.getWindSpeed() != null) {
                windSum += s.getWindSpeed();
                windN++;
            }
            if (s.getPrecipitation() != null) {
                precipSum += s.getPrecipitation();
            }
        }
        return new WeatherAggregate(
                tempN > 0 ? tempSum / tempN : null,
                precipSum,
                windN > 0 ? windSum / windN : null
        );
    }

    private AgroAggregate aggregateAgronomy(UUID fieldId, UUID cropId) {
        FieldCropAssignment assignment = assignmentRepository
                .findFirstByFieldIdAndCropIdOrderBySeasonYearDesc(fieldId, cropId)
                .orElse(null);
        if (assignment == null) {
            return new AgroAggregate(null, 0);
        }
        double fertilizer = 0;
        boolean anyFertilizer = false;
        int irrigations = 0;
        for (FieldOperation op : operationRepository.findByFieldCropAssignmentId(assignment.getId())) {
            String type = op.getOperationType() == null ? "" : op.getOperationType().toUpperCase();
            if (type.contains("FERTIL") || type.contains("УДОБР")) {
                if (op.getDose() != null) {
                    fertilizer += op.getDose();
                    anyFertilizer = true;
                }
            } else if (type.contains("IRRIG") || type.contains("ОРОШ") || type.contains("ПОЛИВ")) {
                irrigations++;
            }
        }
        return new AgroAggregate(anyFertilizer ? fertilizer : null, irrigations);
    }

    private YieldForecast persist(
            UUID fieldId, UUID cropId, UUID userId,
            ForecastCalculator.Result result, WeatherAggregate weather, AgroAggregate agro,
            List<ForecastCalculator.HistoryPoint> points
    ) {
        YieldForecast forecast = new YieldForecast();
        forecast.setId(UUID.randomUUID());
        forecast.setFieldId(fieldId);
        forecast.setCropId(cropId);
        forecast.setRequestedByUserId(userId);
        forecast.setForecastDate(Instant.now());
        forecast.setYieldValue(result.yieldValue());
        forecast.setStatus("READY");
        forecast.setModelVersion(MODEL_VERSION);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("model", MODEL_VERSION);
        summary.put("baseYield", result.baseYield());
        summary.put("radiationLimited", result.radiationLimited());
        summary.put("moistureLimited", result.moistureLimited());
        summary.put("nutrientLimited", result.nutrientLimited());
        summary.put("limitingFactor", result.limitingFactor());
        summary.put("weatherFactor", result.weatherFactor());
        summary.put("agroFactor", result.agroFactor());
        summary.put("weatherApplied", result.weatherApplied());
        summary.put("agroApplied", result.agroApplied());
        summary.put("historySeasons", points.stream().map(ForecastCalculator.HistoryPoint::seasonYear).toList());
        summary.put("avgTemp", weather.avgTemp());
        summary.put("totalPrecip", weather.totalPrecip());
        summary.put("avgWind", weather.avgWind());
        summary.put("fertilizerKgHa", agro.fertilizerKgHa());
        summary.put("irrigations", agro.irrigations());
        forecast.setInputSummary(summary);

        return forecastRepository.save(forecast);
    }

    /**
     * Ретроспективная оценка качества базовой модели по схеме leave-one-out:
     * каждый исторический сезон прогнозируется по остальным, считаются MAE/RMSE/R².
     * Возвращает {@code null}, если истории недостаточно (менее 3 сезонов).
     */
    private ForecastResponse.ForecastMetrics retrospectiveMetrics(List<ForecastCalculator.HistoryPoint> points) {
        if (points.size() < 3) {
            return null;
        }
        double mean = points.stream().mapToDouble(ForecastCalculator.HistoryPoint::yieldValue).average().orElse(0);
        double absSum = 0, sqSum = 0, totalSs = 0;
        for (int i = 0; i < points.size(); i++) {
            List<ForecastCalculator.HistoryPoint> rest = new ArrayList<>(points);
            rest.remove(i);
            double predicted = calculator.weightedBaseYield(rest);
            double actual = points.get(i).yieldValue();
            double err = actual - predicted;
            absSum += Math.abs(err);
            sqSum += err * err;
            totalSs += (actual - mean) * (actual - mean);
        }
        int n = points.size();
        double mae = absSum / n;
        double rmse = Math.sqrt(sqSum / n);
        double r2 = totalSs == 0 ? 0 : 1 - (sqSum / totalSs);
        return new ForecastResponse.ForecastMetrics(round2(mae), round2(rmse), round2(r2), n);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private record WeatherAggregate(Double avgTemp, Double totalPrecip, Double avgWind) {}

    private record AgroAggregate(Double fertilizerKgHa, int irrigations) {}
}
