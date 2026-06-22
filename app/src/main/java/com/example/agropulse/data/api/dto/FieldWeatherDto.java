package com.example.agropulse.data.api.dto;

/** Текущая погода и ФАР по полю/региону (OpenWeatherMap + расчёт радиации). */
public class FieldWeatherDto {
    public Double temperature;
    public Double humidity;
    public Double windSpeed;
    public Double precip;
    public Integer clouds;
    public String description;
    public Double far;
    public String source;
}
