package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Архивная урожайность по полю и культуре за сезон. Таблица {@code historical_yield_records} (V9).
 */
@Entity
@Table(name = "historical_yield_records")
public class HistoricalYieldRecord {

    @Id
    private UUID id;

    @Column(name = "field_id", nullable = false)
    private UUID fieldId;

    @Column(name = "crop_id", nullable = false)
    private UUID cropId;

    @Column(name = "season_year", nullable = false)
    private int seasonYear;

    @Column(name = "yield_value", nullable = false)
    private double yieldValue;

    public UUID getId() {
        return id;
    }

    public UUID getFieldId() {
        return fieldId;
    }

    public UUID getCropId() {
        return cropId;
    }

    public int getSeasonYear() {
        return seasonYear;
    }

    public double getYieldValue() {
        return yieldValue;
    }
}
