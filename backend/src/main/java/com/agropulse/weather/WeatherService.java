package com.agropulse.weather;

import com.agropulse.field.model.Field;
import com.agropulse.field.repository.FieldRepository;
import com.agropulse.weather.dto.FieldWeatherDto;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Погода + ФАР для поля или региона. Реальные запросы к OpenWeatherMap делаются только
 * по расписанию ({@link WeatherScheduler}, 2 раза в день + при старте), результат кешируется;
 * эндпоинты отдают данные из кеша (без обращения к внешнему API на каждый запрос).
 */
@Service
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    private final OpenWeatherClient client;
    private final RadiationService radiation;
    private final FieldRepository fieldRepository;
    private final double defaultLat;
    private final double defaultLon;

    /** Кеш погоды по округлённым координатам. */
    private final Map<String, FieldWeatherDto> cache = new ConcurrentHashMap<>();

    public WeatherService(
            OpenWeatherClient client,
            RadiationService radiation,
            FieldRepository fieldRepository,
            @Value("${agropulse.openweather.default-lat:51.7373}") double defaultLat,
            @Value("${agropulse.openweather.default-lon:36.1873}") double defaultLon) {
        this.client = client;
        this.radiation = radiation;
        this.fieldRepository = fieldRepository;
        this.defaultLat = defaultLat;
        this.defaultLon = defaultLon;
    }

    // --- чтение (из кеша) ---

    public FieldWeatherDto byCoords(double lat, double lon) {
        FieldWeatherDto cached = cache.get(key(lat, lon));
        if (cached != null) {
            return cached;
        }
        // Пока кеш не наполнен (до первого обновления) — отдаём только расчётный ФАР.
        double far = radiation.dailyFar(lat, LocalDate.now().getDayOfYear(), null);
        return new FieldWeatherDto(null, null, null, null, null, null, round1(far), "demo");
    }

    public FieldWeatherDto byField(UUID fieldId) {
        Field field = fieldRepository.findById(fieldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Поле не найдено"));
        boolean ok = validCoords(field.getLatitude(), field.getLongitude());
        double lat = ok ? field.getLatitude() : defaultLat;
        double lon = ok ? field.getLongitude() : defaultLon;
        return byCoords(lat, lon);
    }

    public FieldWeatherDto defaultRegion() {
        return byCoords(defaultLat, defaultLon);
    }

    // --- обновление (реальные запросы к OWM, вызывается по расписанию) ---

    /** Обновляет кеш: регион по умолчанию + координаты всех полей. */
    public void refreshAll() {
        if (!client.isConfigured()) {
            log.info("OpenWeatherMap API key не задан — обновление погоды пропущено");
            return;
        }
        int updated = fetchAndCache(defaultLat, defaultLon) ? 1 : 0;
        for (Field f : fieldRepository.findAll()) {
            if (validCoords(f.getLatitude(), f.getLongitude())) {
                if (fetchAndCache(f.getLatitude(), f.getLongitude())) {
                    updated++;
                }
            }
        }
        log.info("Погода обновлена из OpenWeatherMap: {} точек", updated);
    }

    private boolean fetchAndCache(double lat, double lon) {
        int doy = LocalDate.now().getDayOfYear();
        OpenWeatherClient.OwmResponse owm = client.fetch(lat, lon);
        if (owm == null || owm.main() == null) {
            return false; // не затираем предыдущее значение в кеше
        }
        Integer clouds = owm.clouds() != null ? owm.clouds().all() : null;
        double far = radiation.dailyFar(lat, doy, clouds);
        Double precip = owm.rain() != null ? owm.rain().oneHour() : null;
        String desc = owm.weather() != null && !owm.weather().isEmpty()
                ? owm.weather().get(0).description() : null;
        FieldWeatherDto dto = new FieldWeatherDto(
                round1(owm.main().temp()),
                owm.main().humidity(),
                owm.wind() != null ? owm.wind().speed() : null,
                precip,
                clouds,
                desc,
                round1(far),
                "openweathermap");
        cache.put(key(lat, lon), dto);
        return true;
    }

    private boolean validCoords(Double lat, Double lon) {
        return lat != null && lon != null
                && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180;
    }

    private String key(double lat, double lon) {
        return String.format("%.2f,%.2f", lat, lon);
    }

    private Double round1(Double v) {
        return v == null ? null : Math.round(v * 10.0) / 10.0;
    }
}
