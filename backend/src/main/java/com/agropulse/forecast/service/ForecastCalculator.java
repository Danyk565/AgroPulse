package com.agropulse.forecast.service;

import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Прозрачная (объяснимая) модель прогноза урожайности — основной рабочий алгоритм MVP.
 *
 * <p>Логика умышленно простая и совпадает с функцией генерации целевой переменной в
 * эталонной модели {@code ml/training/forecast_model.py}, поэтому формула и Random Forest
 * рассказывают одну и ту же историю:
 *
 * <pre>
 *   прогноз = базовая_урожайность × погодный_коэффициент × агро_коэффициент
 * </pre>
 *
 * <ul>
 *   <li><b>базовая_урожайность</b> — взвешенное по свежести среднее исторической урожайности
 *       (более поздние сезоны весят больше);</li>
 *   <li><b>погодный_коэффициент</b> — отклонение осадков/температуры/ветра сезона от нормы;</li>
 *   <li><b>агро_коэффициент</b> — внесённые удобрения и число орошений относительно нормы.</li>
 * </ul>
 *
 * Класс не зависит от Spring/JPA — это чистая логика, пригодная для модульного тестирования.
 */
@Component
public class ForecastCalculator {

    /** Оптимум суммарных осадков за вегетационный период, мм. */
    static final double OPTIMAL_PRECIP_MM = 250.0;
    /** Оптимальная средняя температура, °C. */
    static final double OPTIMAL_TEMP_C = 18.0;
    /** Норма внесения удобрений, кг/га. */
    static final double FERTILIZER_NORM_KG_HA = 120.0;

    /** Сезонные осадки по умолчанию, мм (если нет метеоданных). */
    static final double DEFAULT_SEASON_PRECIP_MM = 300.0;
    /** Запас продуктивной влаги в почве по умолчанию, мм. */
    static final double DEFAULT_SOIL_MOISTURE_MM = 150.0;
    /** 1 МДж/м² = 2,388·10⁶ ккал/га. */
    static final double MJ_M2_TO_KCAL_HA = 2.388e6;

    public record HistoryPoint(int seasonYear, double yieldValue) {}

    /** Коэффициенты культуры для модели программирования урожая (Каюмов). */
    public record CropParams(
            double kfar,          // КПД ФАР, %
            double calorie,       // калорийность сухого в-ва, ккал/кг
            double waterCoeff,    // коэффициент водопотребления Кw, мм·га/ц
            double harvestIndex,  // доля хозяйственно-полезной части (Кхоз)
            double stdMoisture    // стандартная влажность продукции, %
    ) {
        public static CropParams defaults() {
            return new CropParams(2.0, 4500, 450, 0.40, 14);
        }
    }

    /** Входные данные модели. Погодные/агро/ФАР-поля могут быть {@code null}. */
    public record Inputs(
            List<HistoryPoint> history,
            Double avgTemp,
            Double totalPrecip,
            Double avgWind,
            Double fertilizerKgHa,
            int irrigations,
            Double farSeasonalMj,   // сезонный приход ФАР, МДж/м²
            Double soilMoistureMm,  // запас продуктивной влаги в почве, мм
            CropParams crop
    ) {}

    public record Result(
            double yieldValue,
            double baseYield,
            double radiationLimited,   // ПУ по ФАР
            double moistureLimited,    // ДВУ по влагообеспеченности
            double nutrientLimited,    // по обеспеченности питанием
            String limitingFactor,     // RADIATION | MOISTURE | NUTRIENT
            double weatherFactor,
            double agroFactor,
            boolean weatherApplied,
            boolean agroApplied
    ) {}

    /**
     * Модель программирования урожая (Каюмов): считаем три уровня урожайности —
     * по приходу ФАР, по влагообеспеченности и по обеспеченности питанием — и берём минимум
     * (закон ограничивающего фактора). Это совпадает с целевой переменной эталонной ML-модели.
     */
    public Result calculate(Inputs in) {
        double base = weightedBaseYield(in.history());
        CropParams c = in.crop() != null ? in.crop() : CropParams.defaults();

        // 1) Потенциальная урожайность по ФАР:  У = Q_фар · К / (100 · q), пересчёт к хоз. урожаю.
        double radiation;
        if (in.farSeasonalMj() != null && in.farSeasonalMj() > 0) {
            double qFar = in.farSeasonalMj() * MJ_M2_TO_KCAL_HA;                  // ккал/га
            double dryBiomassKgHa = qFar * c.kfar() / (100.0 * c.calorie());      // кг/га сухой биомассы
            double economicKgHa = dryBiomassKgHa * c.harvestIndex() * 100.0 / (100.0 - c.stdMoisture());
            radiation = economicKgHa / 1000.0;                                    // т/га
        } else {
            radiation = base * 1.15;
        }

        // 2) Действительно возможная урожайность по влаге:  Убиол = 100 · W / Кw.
        double precip = in.totalPrecip() != null ? in.totalPrecip() : DEFAULT_SEASON_PRECIP_MM;
        double soil = in.soilMoistureMm() != null ? in.soilMoistureMm() : DEFAULT_SOIL_MOISTURE_MM;
        double w = precip + soil;
        double moistBiomassCgHa = 100.0 * w / c.waterCoeff();                     // ц/га сухой биомассы
        double moisture = moistBiomassCgHa * c.harvestIndex() * (100.0 / (100.0 - c.stdMoisture())) / 10.0;

        // 3) Урожайность по питанию: уровень агротехники (удобрения/орошение) относительно нормы.
        double fertRatio = (in.fertilizerKgHa() != null && in.fertilizerKgHa() > 0)
                ? clamp(in.fertilizerKgHa() / FERTILIZER_NORM_KG_HA, 0.6, 1.3) : 1.0;
        double irrigationBonus = 1.0 + 0.02 * Math.min(in.irrigations(), 4);
        double nutrient = base * fertRatio * irrigationBonus;

        // Прогноз — лимитирующий фактор (минимум из трёх уровней).
        double minVal = Math.min(radiation, Math.min(moisture, nutrient));
        String limiting = minVal == radiation ? "RADIATION" : (minVal == moisture ? "MOISTURE" : "NUTRIENT");
        double yield = Math.max(base * 0.5, minVal);

        double weather = weatherFactor(in.avgTemp(), in.totalPrecip(), in.avgWind());
        double agro = agroFactor(in.fertilizerKgHa(), in.irrigations());
        boolean weatherApplied = in.avgTemp() != null || in.totalPrecip() != null || in.avgWind() != null;
        boolean agroApplied = (in.fertilizerKgHa() != null && in.fertilizerKgHa() > 0) || in.irrigations() > 0;

        return new Result(
                round2(yield), round2(base),
                round2(radiation), round2(moisture), round2(nutrient), limiting,
                round3(weather), round3(agro), weatherApplied, agroApplied);
    }

    /** Взвешенное по свежести среднее исторической урожайности. */
    double weightedBaseYield(List<HistoryPoint> history) {
        if (history == null || history.isEmpty()) {
            throw new IllegalArgumentException("history must not be empty");
        }
        int maxYear = history.stream().mapToInt(HistoryPoint::seasonYear).max().orElseThrow();
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        for (HistoryPoint p : history) {
            double weight = 1.0 / (maxYear - p.seasonYear() + 1);
            weightedSum += weight * p.yieldValue();
            weightTotal += weight;
        }
        return weightedSum / weightTotal;
    }

    /** Погодный коэффициент в диапазоне [0.6, 1.3]; при отсутствии данных — 1.0. */
    double weatherFactor(Double avgTemp, Double totalPrecip, Double avgWind) {
        if (avgTemp == null && totalPrecip == null && avgWind == null) {
            return 1.0;
        }
        double factor = 1.0;
        if (totalPrecip != null) {
            double precipRatio = clamp(totalPrecip / OPTIMAL_PRECIP_MM, 0.5, 1.5);
            factor += 0.35 * (precipRatio - 1.0);
        }
        if (avgTemp != null) {
            factor -= 0.02 * Math.abs(avgTemp - OPTIMAL_TEMP_C);
        }
        if (avgWind != null) {
            factor -= 0.015 * Math.max(0.0, avgWind - 5.0);
        }
        return clamp(factor, 0.6, 1.3);
    }

    /** Агрокоэффициент в диапазоне [0.7, 1.4]; при отсутствии данных — 1.0. */
    double agroFactor(Double fertilizerKgHa, int irrigations) {
        double factor = 1.0;
        if (fertilizerKgHa != null && fertilizerKgHa > 0) {
            double fertRatio = clamp(fertilizerKgHa / FERTILIZER_NORM_KG_HA, 0.0, 1.5);
            factor += 0.20 * (fertRatio - 1.0);
        }
        factor += 0.03 * Math.min(irrigations, 4);
        return clamp(factor, 0.7, 1.4);
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
