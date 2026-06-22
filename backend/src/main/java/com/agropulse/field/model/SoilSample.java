package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** Проба почвы по полю (агрохимический анализ). Таблица {@code soil_samples} (V8). */
@Entity
@Table(name = "soil_samples")
public class SoilSample {

    @Id
    private UUID id;

    @Column(name = "field_id", nullable = false)
    private UUID fieldId;

    @Column(name = "sampled_at", nullable = false)
    private LocalDate sampledAt;

    @Column(name = "depth_from")
    private Double depthFrom;

    @Column(name = "depth_to")
    private Double depthTo;

    @Column(name = "source")
    private String source;

    public UUID getId() {
        return id;
    }

    public UUID getFieldId() {
        return fieldId;
    }

    public LocalDate getSampledAt() {
        return sampledAt;
    }

    public Double getDepthFrom() {
        return depthFrom;
    }

    public Double getDepthTo() {
        return depthTo;
    }

    public String getSource() {
        return source;
    }
}
