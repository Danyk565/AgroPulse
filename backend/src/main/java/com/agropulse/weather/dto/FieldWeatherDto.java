package com.agropulse.weather.dto;

/**
 * Текущая погода и агроклиматика по полю.
 * Метео (температура/влажность/ветер/осадки/облачность/описание) — из OpenWeatherMap;
 * ФАР — астрономический расчёт по широте и дате с поправкой на облачность.
 */
public record FieldWeatherDto(
        Double temperature,   // °C
        Double humidity,      // %
        Double windSpeed,     // м/с
        Double precip,        // мм (за последний час, если есть)
        Integer clouds,       // %
        String description,   // словесное описание
        Double far,           // ФАР, МДж/м² за сутки
        String source         // "openweathermap" | "demo"
) {
}
