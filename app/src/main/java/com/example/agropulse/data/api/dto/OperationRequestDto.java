package com.example.agropulse.data.api.dto;

public class OperationRequestDto {
    public String cropId;
    public String operationType;
    public String productName;
    public Double dose;
    public String doseUnit;
    public String method;
    public String notes;

    public OperationRequestDto(String cropId, String operationType, String productName,
                               Double dose, String doseUnit, String method, String notes) {
        this.cropId = cropId;
        this.operationType = operationType;
        this.productName = productName;
        this.dose = dose;
        this.doseUnit = doseUnit;
        this.method = method;
        this.notes = notes;
    }
}
