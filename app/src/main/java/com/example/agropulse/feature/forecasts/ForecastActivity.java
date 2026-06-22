package com.example.agropulse.feature.forecasts;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.data.api.dto.ForecastRequestDto;
import com.example.agropulse.data.api.dto.ForecastResponseDto;
import com.example.agropulse.data.api.dto.LatestForecastDto;
import com.example.agropulse.data.api.dto.ReportRequestDto;
import com.example.agropulse.data.api.dto.ReportResponseDto;
import com.example.agropulse.databinding.ActivityForecastBinding;
import com.example.agropulse.feature.fields.FieldDialog;
import com.example.agropulse.feature.observations.ObservationsActivity;
import com.example.agropulse.feature.reports.ReportsActivity;
import com.example.agropulse.util.BottomNavHelper;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Экран «Прогноз»: карточка поля, прогнозируемая урожайность, динамика прогноза роста
 * (краткосрочный прогноз, FR-031), ключевые факторы и рекомендация.
 *
 * <p>Если экран открыт с переданным полем (из списка «Мои поля»), выполняется реальный
 * {@code POST /v1/fields/{id}/forecasts} и шапка/значение заполняются ответом бэкенда.
 * Без переданного поля показывается оформительский пример (как остальные экраны).
 */
public class ForecastActivity extends AppCompatActivity {

    public static final String EXTRA_FIELD_ID = "extra_field_id";
    public static final String EXTRA_CROP_ID = "extra_crop_id";
    public static final String EXTRA_FIELD_NAME = "extra_field_name";
    public static final String EXTRA_CROP_NAME = "extra_crop_name";
    public static final String EXTRA_LOCATION = "extra_location";
    public static final String EXTRA_AREA = "extra_area";

    private ActivityForecastBinding binding;
    private String fieldId;
    private String cropId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForecastBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        bindFactors();
        bindChart();
        setupBottomNav();

        fieldId = getIntent().getStringExtra(EXTRA_FIELD_ID);
        cropId = getIntent().getStringExtra(EXTRA_CROP_ID);
        if (fieldId != null) {
            prefillHeader();
            loadLogos();
            binding.cardFieldHeader.setOnClickListener(v -> openObservations());
            binding.btnEditField.setVisibility(View.VISIBLE);
            binding.btnEditField.setOnClickListener(v -> editField());
            binding.btnGenerateReport.setVisibility(View.VISIBLE);
            binding.btnGenerateReport.setOnClickListener(v -> generateReport());
            requestForecast(fieldId, cropId);
        } else {
            loadLatestForTab();
        }
    }

    private void loadLogos() {
        CropLogoLoader.load(cropId, binding.imageFieldLogo, R.drawable.ic_forecast_corn);
        CropLogoLoader.load(cropId, binding.imageYieldLogo, R.drawable.ic_forecast_corn);
    }

    /** Открывает диалог редактирования текущего поля (карандаш в карточке поля). */
    private void editField() {
        if (fieldId == null) {
            return;
        }
        ApiProvider.ensureSession(this);
        ApiProvider.api().getFields().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<FieldDto>> call, @NonNull Response<List<FieldDto>> response) {
                FieldDto target = findField(response.body());
                if (target == null) {
                    Toast.makeText(ForecastActivity.this, R.string.fields_load_error, Toast.LENGTH_LONG).show();
                    return;
                }
                FieldDialog.show(ForecastActivity.this, target, ForecastActivity.this::reloadAfterEdit);
            }

            @Override
            public void onFailure(@NonNull Call<List<FieldDto>> call, @NonNull Throwable t) {
                Toast.makeText(ForecastActivity.this, R.string.fields_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** После сохранения/удаления поля — обновляем шапку и пересчитываем прогноз (культура могла измениться). */
    private void reloadAfterEdit() {
        ApiProvider.api().getFields().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<FieldDto>> call, @NonNull Response<List<FieldDto>> response) {
                FieldDto target = findField(response.body());
                if (target == null) {
                    Toast.makeText(ForecastActivity.this, R.string.fields_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                binding.textFieldName.setText(target.name);
                if (target.cropName != null) {
                    binding.textCropValue.setText(target.cropName);
                }
                setMeta(target.area, target.locationLabel);
                cropId = target.cropId;
                loadLogos();
                requestForecast(fieldId, cropId);
            }

            @Override
            public void onFailure(@NonNull Call<List<FieldDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private FieldDto findField(List<FieldDto> fields) {
        if (fields == null) {
            return null;
        }
        for (FieldDto f : fields) {
            if (f.id != null && f.id.equals(fieldId)) {
                return f;
            }
        }
        return null;
    }

    /** Вкладка «Прогноз» без выбранного поля — показываем последний прогноз пользователя. */
    private void loadLatestForTab() {
        ApiProvider.ensureSession(this);
        ApiProvider.api().getLatestForecast().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<LatestForecastDto> call, @NonNull Response<LatestForecastDto> response) {
                LatestForecastDto f = response.body();
                if (!response.isSuccessful() || f == null) {
                    return;
                }
                if (f.fieldName != null) {
                    binding.textFieldName.setText(f.fieldName);
                }
                if (f.cropName != null) {
                    binding.textCropValue.setText(f.cropName);
                }
                binding.textPredictedValue.setText(formatValue(f.yieldValue));
                if (f.unit != null) {
                    binding.textPredictedUnit.setText(f.unit);
                }
                binding.textCalcDate.setText(getString(R.string.forecast_calc_date_format, formatDate(f.forecastDate)));
                binding.textDeltaArrow.setText("");
                binding.textDelta.setText("по последнему расчёту");
                CropLogoLoader.load(f.cropId, binding.imageFieldLogo, R.drawable.ic_forecast_corn);
                CropLogoLoader.load(f.cropId, binding.imageYieldLogo, R.drawable.ic_forecast_corn);
            }

            @Override
            public void onFailure(@NonNull Call<LatestForecastDto> call, @NonNull Throwable t) {
            }
        });
    }

    private void generateReport() {
        if (cropId == null) {
            return;
        }
        binding.btnGenerateReport.setEnabled(false);
        ApiProvider.api().createReport(fieldId, new ReportRequestDto(cropId)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ReportResponseDto> call, @NonNull Response<ReportResponseDto> response) {
                binding.btnGenerateReport.setEnabled(true);
                if (response.isSuccessful()) {
                    Toast.makeText(ForecastActivity.this, R.string.forecast_report_created, Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(ForecastActivity.this, ReportsActivity.class));
                } else {
                    Toast.makeText(ForecastActivity.this, R.string.forecast_report_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ReportResponseDto> call, @NonNull Throwable t) {
                binding.btnGenerateReport.setEnabled(true);
                Toast.makeText(ForecastActivity.this, R.string.forecast_report_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openObservations() {
        Intent intent = new Intent(this, ObservationsActivity.class);
        intent.putExtra(ObservationsActivity.EXTRA_FIELD_ID, getIntent().getStringExtra(EXTRA_FIELD_ID));
        intent.putExtra(ObservationsActivity.EXTRA_CROP_ID, getIntent().getStringExtra(EXTRA_CROP_ID));
        intent.putExtra(ObservationsActivity.EXTRA_FIELD_NAME, getIntent().getStringExtra(EXTRA_FIELD_NAME));
        intent.putExtra(ObservationsActivity.EXTRA_CROP_NAME, getIntent().getStringExtra(EXTRA_CROP_NAME));
        startActivity(intent);
    }

    private void prefillHeader() {
        Intent i = getIntent();
        String name = i.getStringExtra(EXTRA_FIELD_NAME);
        String crop = i.getStringExtra(EXTRA_CROP_NAME);
        String location = i.getStringExtra(EXTRA_LOCATION);
        double area = i.getDoubleExtra(EXTRA_AREA, 0);

        if (name != null) {
            binding.textFieldName.setText(name);
        }
        if (crop != null) {
            binding.textCropValue.setText(crop);
        }
        setMeta(area, location);
    }

    private void setMeta(double area, String location) {
        StringBuilder meta = new StringBuilder();
        if (area > 0) {
            meta.append(String.format(Locale.US, "%.0f га", area));
        }
        if (location != null && !location.isBlank()) {
            if (meta.length() > 0) {
                meta.append(" • ");
            }
            meta.append(location);
        }
        if (meta.length() > 0) {
            binding.textFieldMeta.setText(meta.toString());
        }
    }

    private void requestForecast(String fieldId, String cropId) {
        if (cropId == null) {
            Toast.makeText(this, getString(R.string.forecast_missing_data, getString(R.string.fields_crop_none)),
                    Toast.LENGTH_LONG).show();
            binding.textPredictedValue.setText("—");
            return;
        }
        ApiProvider.ensureSession(this);
        ApiProvider.api().createForecast(fieldId, new ForecastRequestDto(cropId)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ForecastResponseDto> call,
                                   @NonNull Response<ForecastResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    renderForecast(response.body());
                } else if (response.code() == 409) {
                    Toast.makeText(ForecastActivity.this,
                            getString(R.string.forecast_missing_data, "историческая урожайность"),
                            Toast.LENGTH_LONG).show();
                    binding.textPredictedValue.setText("—");
                } else {
                    Toast.makeText(ForecastActivity.this, R.string.forecast_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ForecastResponseDto> call, @NonNull Throwable t) {
                Toast.makeText(ForecastActivity.this, R.string.forecast_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderForecast(ForecastResponseDto forecast) {
        binding.textPredictedValue.setText(formatValue(forecast.yieldValue));
        if (forecast.unit != null) {
            binding.textPredictedUnit.setText(forecast.unit);
        }
        if (forecast.cropName != null) {
            binding.textCropValue.setText(forecast.cropName);
        }
        binding.textCalcDate.setText(
                getString(R.string.forecast_calc_date_format, formatDate(forecast.forecastDate)));

        if (forecast.breakdown != null && forecast.breakdown.baseYield > 0) {
            double base = forecast.breakdown.baseYield;
            int pct = (int) Math.round((forecast.yieldValue - base) / base * 100.0);
            binding.textDeltaArrow.setText(pct >= 0 ? "↑" : "↓");
            binding.textDelta.setText(getString(R.string.forecast_delta_value, Math.abs(pct)));
        }
    }

    private String formatValue(double value) {
        return String.format(Locale.US, "%.1f", value).replace('.', ',');
    }

    /** ISO-дата вида 2026-06-20T10:15:30Z → 20.06.2026 (без java.time, чтобы не требовать desugaring). */
    private String formatDate(String isoDate) {
        if (isoDate == null || isoDate.length() < 10) {
            return "";
        }
        String[] parts = isoDate.substring(0, 10).split("-");
        if (parts.length != 3) {
            return isoDate.substring(0, 10);
        }
        return parts[2] + "." + parts[1] + "." + parts[0];
    }

    private void bindFactors() {
        binding.factorMoisture.iconFactor.setImageResource(R.drawable.ic_factor_moisture);
        binding.factorMoisture.textFactor.setText(R.string.forecast_factor_moisture);

        binding.factorTemp.iconFactor.setImageResource(R.drawable.ic_factor_temp);
        binding.factorTemp.textFactor.setText(R.string.forecast_factor_temp);

        binding.factorRain.iconFactor.setImageResource(R.drawable.ic_factor_rain);
        binding.factorRain.textFactor.setText(R.string.forecast_factor_rain);

        binding.factorFeed.iconFactor.setImageResource(R.drawable.ic_factor_feed);
        binding.factorFeed.textFactor.setText(R.string.forecast_factor_feed);
    }

    private void bindChart() {
        float[] values = {6.2f, 6.9f, 7.6f, 8.1f, 8.4f};
        String[] weeks = {"Нед. 18", "Нед. 19", "Нед. 20", "Нед. 21", "Нед. 22"};
        String[] ranges = {"27 апр – 3 мая", "4 – 10 мая", "11 – 17 мая", "18 – 24 мая", "25 – 31 мая"};
        binding.chartTrend.setUnit(getString(R.string.forecast_chart_unit));
        binding.chartTrend.setData(values, weeks, ranges);
    }

    private void setupBottomNav() {
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_forecast, false);
    }
}
