package com.example.agropulse.data.api.dto;

public class FieldRequestDto {
    public String name;
    public String locationLabel;
    public double area;
    public String soilType;
    public Double latitude;
    public Double longitude;
    public String cropId;
    public String npkAvailable;
    public Double plantingDensity;
    public Double leafArea;

    public FieldRequestDto(String name, String locationLabel, double area,
                           String soilType, Double latitude, Double longitude, String cropId,
                           String npkAvailable, Double plantingDensity, Double leafArea) {
        this.name = name;
        this.locationLabel = locationLabel;
        this.area = area;
        this.soilType = soilType;
        this.latitude = latitude;
        this.longitude = longitude;
        this.cropId = cropId;
        this.npkAvailable = npkAvailable;
        this.plantingDensity = plantingDensity;
        this.leafArea = leafArea;
    }
}
