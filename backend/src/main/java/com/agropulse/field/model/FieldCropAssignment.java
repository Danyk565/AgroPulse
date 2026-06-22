package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Привязка культуры к полю в рамках сезона. Таблица {@code field_crop_assignments} (V3).
 */
@Entity
@Table(name = "field_crop_assignments")
public class FieldCropAssignment {

    @Id
    private UUID id;

    @Column(name = "field_id", nullable = false)
    private UUID fieldId;

    @Column(name = "crop_id", nullable = false)
    private UUID cropId;

    @Column(name = "season_year", nullable = false)
    private int seasonYear;

    @Column(name = "start_date")
    private LocalDate startDate;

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

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setFieldId(UUID fieldId) {
        this.fieldId = fieldId;
    }

    public void setCropId(UUID cropId) {
        this.cropId = cropId;
    }

    public void setSeasonYear(int seasonYear) {
        this.seasonYear = seasonYear;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
}
