package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Наблюдение за состоянием посевов. Таблица {@code observations} (V4). */
@Entity
@Table(name = "observations")
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "field_id", nullable = false)
    private UUID fieldId;

    @Column(name = "crop_id", nullable = false)
    private UUID cropId;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(name = "growth_stage", nullable = false, length = 100)
    private String growthStage;

    @Column(name = "plant_height")
    private Double plantHeight;

    @Column(name = "leaf_condition", length = 255)
    private String leafCondition;

    @Column(name = "soil_condition", length = 255)
    private String soilCondition;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    public UUID getId() {
        return id;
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

    public Instant getObservedAt() {
        return observedAt;
    }

    public void setObservedAt(Instant observedAt) {
        this.observedAt = observedAt;
    }

    public String getGrowthStage() {
        return growthStage;
    }

    public void setGrowthStage(String growthStage) {
        this.growthStage = growthStage;
    }

    public Double getPlantHeight() {
        return plantHeight;
    }

    public void setPlantHeight(Double plantHeight) {
        this.plantHeight = plantHeight;
    }

    public String getLeafCondition() {
        return leafCondition;
    }

    public void setLeafCondition(String leafCondition) {
        this.leafCondition = leafCondition;
    }

    public String getSoilCondition() {
        return soilCondition;
    }

    public void setSoilCondition(String soilCondition) {
        this.soilCondition = soilCondition;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public UUID getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(UUID createdByUserId) {
        this.createdByUserId = createdByUserId;
    }
}
