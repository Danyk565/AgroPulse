package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Сельскохозяйственное поле. Таблица {@code fields} (V3, V13). */
@Entity
@Table(name = "fields")
public class Field {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "location_label")
    private String locationLabel;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "soil_type", length = 100)
    private String soilType;

    @Column(name = "area", nullable = false)
    private double area;

    @Column(name = "status", nullable = false, length = 50)
    private String status = "ACTIVE";

    @Column(name = "assigned_agronomist_id")
    private UUID assignedAgronomistId;

    @Column(name = "npk_available", length = 100)
    private String npkAvailable;

    @Column(name = "planting_density")
    private Double plantingDensity;

    @Column(name = "leaf_area")
    private Double leafArea;

    public UUID getId() {
        return id;
    }

    public String getNpkAvailable() {
        return npkAvailable;
    }

    public void setNpkAvailable(String npkAvailable) {
        this.npkAvailable = npkAvailable;
    }

    public Double getPlantingDensity() {
        return plantingDensity;
    }

    public void setPlantingDensity(Double plantingDensity) {
        this.plantingDensity = plantingDensity;
    }

    public Double getLeafArea() {
        return leafArea;
    }

    public void setLeafArea(Double leafArea) {
        this.leafArea = leafArea;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocationLabel() {
        return locationLabel;
    }

    public void setLocationLabel(String locationLabel) {
        this.locationLabel = locationLabel;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getSoilType() {
        return soilType;
    }

    public void setSoilType(String soilType) {
        this.soilType = soilType;
    }

    public double getArea() {
        return area;
    }

    public void setArea(double area) {
        this.area = area;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public UUID getAssignedAgronomistId() {
        return assignedAgronomistId;
    }

    public void setAssignedAgronomistId(UUID assignedAgronomistId) {
        this.assignedAgronomistId = assignedAgronomistId;
    }
}
