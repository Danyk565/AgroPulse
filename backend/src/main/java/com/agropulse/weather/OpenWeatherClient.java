package com.agropulse.weather;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Клиент OpenWeatherMap (current weather, бесплатный доступ).
 * {@code GET {base}?lat=&lon=&appid=&units=metric&lang=ru}.
 */
@Component
public class OpenWeatherClient {

    private static final Logger log = LoggerFactory.getLogger(OpenWeatherClient.class);

    private final RestClient rest;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String baseUrl;

    public OpenWeatherClient(
            @Value("${agropulse.openweather.api-key:}") String apiKey,
            @Value("${agropulse.openweather.base-url:https://api.openweathermap.org/data/2.5/weather}") String baseUrl) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(6));
        factory.setReadTimeout(Duration.ofSeconds(6));
        this.rest = RestClient.builder().requestFactory(factory).build();
        this.mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** Возвращает погоду по координатам или {@code null}, если ключ не задан / запрос не удался. */
    public OwmResponse fetch(double lat, double lon) {
        if (!isConfigured()) {
            return null;
        }
        try {
            // Читаем как байты и парсим Jackson'ом — он сам определит UTF-8 (иначе кириллица в
            // описании ломается из-за cp1251 по умолчанию на Windows).
            byte[] body = rest.get()
                    .uri(baseUrl + "?lat={lat}&lon={lon}&appid={key}&units=metric&lang=ru", lat, lon, apiKey)
                    .retrieve()
                    .body(byte[].class);
            return body == null ? null : mapper.readValue(body, OwmResponse.class);
        } catch (Exception e) {
            log.warn("OpenWeatherMap request failed: {}", e.getMessage());
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OwmResponse(
            List<Weather> weather,
            Main main,
            Wind wind,
            Clouds clouds,
            Rain rain,
            String name
    ) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Weather(String description) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Main(Double temp, Double humidity) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Wind(Double speed) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Clouds(Integer all) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Rain(@JsonProperty("1h") Double oneHour) {}
    }
}
