package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Результат агрохиманализа пробы почвы (показатель → значение). Таблица {@code soil_sample_results} (V8). */
@Entity
@Table(name = "soil_sample_results")
public class SoilSampleResult {

    @Id
    private UUID id;

    @Column(name = "soil_sample_id", nullable = false)
    private UUID soilSampleId;

    @Column(name = "indicator_code", nullable = false)
    private String indicatorCode;

    @Column(name = "value", nullable = false)
    private double value;

    @Column(name = "unit", nullable = false)
    private String unit;

    public UUID getId() {
        return id;
    }

    public UUID getSoilSampleId() {
        return soilSampleId;
    }

    public String getIndicatorCode() {
        return indicatorCode;
    }

    public double getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }
}
