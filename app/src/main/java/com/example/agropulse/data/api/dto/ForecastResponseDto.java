package com.example.agropulse.data.api.dto;

public class ForecastResponseDto {
    public String id;
    public String fieldId;
    public String cropId;
    public String cropName;
    public double yieldValue;
    public String unit;
    public String forecastDate;
    public String modelVersion;
    public String status;
    public BreakdownDto breakdown;
    public MetricsDto metrics;

    public static class BreakdownDto {
        public double baseYield;
        public double radiationLimited;
        public double moistureLimited;
        public double nutrientLimited;
        public String limitingFactor;
        public double weatherFactor;
        public double agroFactor;
        public boolean weatherApplied;
        public boolean agroApplied;
    }

    public static class MetricsDto {
        public double mae;
        public double rmse;
        public double r2;
        public int sampleSize;
    }
}
