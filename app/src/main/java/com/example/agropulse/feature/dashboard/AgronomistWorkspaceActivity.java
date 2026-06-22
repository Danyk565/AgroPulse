package com.example.agropulse.feature.dashboard;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.LatestForecastDto;
import com.example.agropulse.databinding.ActivityAgronomistWorkspaceBinding;
import com.example.agropulse.feature.crops.CropsActivity;
import com.example.agropulse.feature.fields.FieldsActivity;
import com.example.agropulse.feature.forecasts.ForecastActivity;
import com.example.agropulse.feature.profile.ProfileActivity;
import com.example.agropulse.feature.reports.ReportsActivity;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AgronomistWorkspaceActivity extends AppCompatActivity {

    public static final String EXTRA_LOGIN = "extra_login";

    private ActivityAgronomistWorkspaceBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAgronomistWorkspaceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String displayName = getSharedPreferences("agropulse_session", MODE_PRIVATE)
                .getString("display_name", null);
        if (displayName == null || displayName.isBlank()) {
            displayName = getIntent().getStringExtra(EXTRA_LOGIN);
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = "Агроном";
        }

        binding.textGreeting.setText(getString(R.string.dashboard_greeting, displayName));
        binding.textProfileName.setText(displayName);
        binding.textAgronomistLogin.setText(displayName);
        binding.textAvatarCircle.setText(displayName.trim().substring(0, 1).toUpperCase());

        binding.cardQuickCrops.setOnClickListener(v -> startActivity(new Intent(this, CropsActivity.class)));
        binding.cardQuickReports.setOnClickListener(v -> startActivity(new Intent(this, ReportsActivity.class)));

        com.example.agropulse.util.BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_home);

        loadLatestForecast();
        loadWeather();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Обновляем «последний прогноз» при каждом возврате на экран (а не только в onCreate),
        // иначе после создания нового прогноза показывался бы старый.
        loadLatestForecast();
    }

    /** Реальная погода региона из OpenWeatherMap (температура/влажность/осадки/описание). */
    private void loadWeather() {
        ApiProvider.api().getWeather().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<com.example.agropulse.data.api.dto.FieldWeatherDto> call,
                                   @NonNull Response<com.example.agropulse.data.api.dto.FieldWeatherDto> response) {
                com.example.agropulse.data.api.dto.FieldWeatherDto w = response.body();
                if (!response.isSuccessful() || w == null) {
                    return;
                }
                if (w.temperature != null) {
                    binding.textWeatherTemp.setText(Math.round(w.temperature) + "°C");
                }
                if (w.description != null && !w.description.isBlank()) {
                    binding.textWeatherDesc.setText(capitalize(w.description));
                }
                binding.textWeatherPrecip.setText(
                        (w.precip != null ? Math.round(w.precip) : 0) + " мм");
                if (w.humidity != null) {
                    binding.textWeatherHumidity.setText(Math.round(w.humidity) + "%");
                }
            }

            @Override
            public void onFailure(@NonNull Call<com.example.agropulse.data.api.dto.FieldWeatherDto> call,
                                  @NonNull Throwable t) {
            }
        });
    }

    private String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void loadLatestForecast() {
        ApiProvider.ensureSession(this);
        ApiProvider.api().getLatestForecast().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<LatestForecastDto> call, @NonNull Response<LatestForecastDto> response) {
                LatestForecastDto f = response.body();
                if (!response.isSuccessful() || f == null) {
                    return; // 204/ошибка — оставляем оформительскую заглушку
                }
                if (f.fieldName != null) {
                    binding.textLastForecastField.setText(f.fieldName);
                }
                if (f.cropName != null) {
                    binding.textLastForecastCrop.setText(f.cropName);
                }
                String unit = f.unit != null ? f.unit : "т/га";
                binding.textLastForecastYield.setText(
                        String.format(Locale.US, "%.1f", f.yieldValue).replace('.', ',') + " " + unit);
                CropLogoLoader.load(f.cropId, binding.imageLastForecastLogo, R.drawable.ic_forecast_corn);
            }

            @Override
            public void onFailure(@NonNull Call<LatestForecastDto> call, @NonNull Throwable t) {
                // нет сети — оставляем заглушку
            }
        });
    }

    private void openForecast() {
        startActivity(new Intent(this, com.example.agropulse.feature.forecasts.ForecastListActivity.class));
    }

    private void openFields() {
        startActivity(new Intent(this, FieldsActivity.class));
    }

    private String extractFirstName(String login) {
        if (login.contains("@")) {
            String localPart = login.split("@")[0];
            String[] parts = localPart.split("\\.");
            if (parts.length > 0) {
                String name = parts[0];
                return name.substring(0, 1).toUpperCase() + name.substring(1);
            }
        }
        return login;
    }
}
