package com.agropulse.weather;

import com.agropulse.weather.dto.FieldWeatherDto;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Погода и ФАР: по региону по умолчанию, по координатам или по конкретному полю. */
@RestController
@RequestMapping("/v1")
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/weather")
    public FieldWeatherDto current(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon) {
        if (lat != null && lon != null) {
            return weatherService.byCoords(lat, lon);
        }
        return weatherService.defaultRegion();
    }

    @GetMapping("/fields/{fieldId}/weather")
    public FieldWeatherDto forField(@PathVariable UUID fieldId) {
        return weatherService.byField(fieldId);
    }

    /** Принудительно обновить погоду из OpenWeatherMap (например, после включения VPN). */
    @PostMapping("/weather/refresh")
    public FieldWeatherDto refresh() {
        weatherService.refreshAll();
        return weatherService.defaultRegion();
    }
}
