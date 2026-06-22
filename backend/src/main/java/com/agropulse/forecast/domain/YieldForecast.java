package com.agropulse.forecast.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Сохранённый результат прогноза урожайности. Таблица {@code yield_forecasts} (V6).
 */
@Entity
@Table(name = "yield_forecasts")
public class YieldForecast {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "field_id", nullable = false)
    private UUID fieldId;

    @Column(name = "crop_id", nullable = false)
    private UUID cropId;

    @Column(name = "requested_by_user_id", nullable = false)
    private UUID requestedByUserId;

    @Column(name = "forecast_date", nullable = false)
    private Instant forecastDate;

    @Column(name = "yield_value", nullable = false)
    private double yieldValue;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "model_version", length = 100)
    private String modelVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_summary")
    private Map<String, Object> inputSummary;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getFieldId() {
        return fieldId;
    }

    public void setFieldId(UUID fieldId) {
        this.fieldId = fieldId;
    }

    public UUID getCropId() {
        return cropId;
    }

    public void setCropId(UUID cropId) {
        this.cropId = cropId;
    }

    public UUID getRequestedByUserId() {
        return requestedByUserId;
    }

    public void setRequestedByUserId(UUID requestedByUserId) {
        this.requestedByUserId = requestedByUserId;
    }

    public Instant getForecastDate() {
        return forecastDate;
    }

    public void setForecastDate(Instant forecastDate) {
        this.forecastDate = forecastDate;
    }

    public double getYieldValue() {
        return yieldValue;
    }

    public void setYieldValue(double yieldValue) {
        this.yieldValue = yieldValue;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public Map<String, Object> getInputSummary() {
        return inputSummary;
    }

    public void setInputSummary(Map<String, Object> inputSummary) {
        this.inputSummary = inputSummary;
    }
}
