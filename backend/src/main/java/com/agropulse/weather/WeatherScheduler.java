package com.agropulse.weather;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Обновляет погоду из OpenWeatherMap по расписанию — 2 раза в день (06:00 и 18:00)
 * и один раз при старте приложения. Между обновлениями эндпоинты отдают данные из кеша.
 */
@Component
public class WeatherScheduler {

    private final WeatherService weatherService;

    public WeatherScheduler(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        weatherService.refreshAll();
    }

    @Scheduled(cron = "${agropulse.openweather.cron:0 0 6,18 * * *}", zone = "Europe/Moscow")
    public void scheduledRefresh() {
        weatherService.refreshAll();
    }
}
