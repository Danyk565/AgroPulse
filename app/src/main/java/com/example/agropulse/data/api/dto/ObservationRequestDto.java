package com.example.agropulse.data.api.dto;

public class ObservationRequestDto {
    public String cropId;
    public String growthStage;
    public Double plantHeight;
    public String leafCondition;
    public String soilCondition;
    public String notes;

    public ObservationRequestDto(String cropId, String growthStage, Double plantHeight,
                                 String leafCondition, String soilCondition, String notes) {
        this.cropId = cropId;
        this.growthStage = growthStage;
        this.plantHeight = plantHeight;
        this.leafCondition = leafCondition;
        this.soilCondition = soilCondition;
        this.notes = notes;
    }
}
