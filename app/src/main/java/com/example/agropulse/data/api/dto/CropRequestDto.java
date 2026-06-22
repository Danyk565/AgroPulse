package com.example.agropulse.data.api.dto;

public class CropRequestDto {
    public String name;
    public String variety;
    public String seasonality;
    public String logoCode;

    public CropRequestDto(String name, String variety, String seasonality, String logoCode) {
        this.name = name;
        this.variety = variety;
        this.seasonality = seasonality;
        this.logoCode = logoCode;
    }
}
