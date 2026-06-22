package com.example.agropulse.feature.fields;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.data.api.dto.ForecastRequestDto;
import com.example.agropulse.data.api.dto.ForecastResponseDto;
import com.example.agropulse.data.api.dto.ObservationResponseDto;
import com.example.agropulse.data.api.dto.OperationResponseDto;
import com.example.agropulse.databinding.ActivityFieldDetailBinding;
import com.example.agropulse.util.BottomNavHelper;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Детальная карточка поля (вкладка «Поля»): параметры, прогноз и ограничивающие факторы
 * (ПУ/ДВУ по ФАР, влаге и питанию — методика Каюмова), погода/климат, почва, питание,
 * историческая динамика и агрооперации.
 *
 * <p>Реальные данные: культура, площадь, расположение, прогноз, стадия, агрооперации, история.
 * Климат/почва/питание пока оформительские (станут реальными после интеграции погоды, P2).
 */
public class FieldDetailActivity extends AppCompatActivity {

    public static final String EXTRA_FIELD_ID = "extra_field_id";
    public static final String EXTRA_CROP_ID = "extra_crop_id";
    public static final String EXTRA_FIELD_NAME = "extra_field_name";
    public static final String EXTRA_CROP_NAME = "extra_crop_name";
    public static final String EXTRA_LOCATION = "extra_location";
    public static final String EXTRA_AREA = "extra_area";

    private ActivityFieldDetailBinding binding;
    private String fieldId;
    private String cropId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFieldDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fieldId = getIntent().getStringExtra(EXTRA_FIELD_ID);
        cropId = getIntent().getStringExtra(EXTRA_CROP_ID);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnEditField.setOnClickListener(v -> editField());
        binding.btnOpenForecast.setOnClickListener(v -> openForecast());

        bindHeader();
        bindClimateDemo();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_fields, false);

        ApiProvider.ensureSession(this);
        loadForecast();
        loadStage();
        loadHistory();
        loadOperations();
        loadWeather();
        loadFieldAgroData();
    }

    /** Реальные погода/ФАР по координатам поля (OpenWeatherMap + расчёт радиации). */
    private void loadWeather() {
        ApiProvider.api().getFieldWeather(fieldId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<com.example.agropulse.data.api.dto.FieldWeatherDto> call,
                                   @NonNull Response<com.example.agropulse.data.api.dto.FieldWeatherDto> response) {
                com.example.agropulse.data.api.dto.FieldWeatherDto w = response.body();
                if (!response.isSuccessful() || w == null) {
                    return;
                }
                if (w.far != null) {
                    binding.textFar.setText(formatVal(w.far) + " МДж/м²");
                }
                if (w.precip != null) {
                    binding.textPrecip.setText(formatVal(w.precip) + " мм");
                }
            }

            @Override
            public void onFailure(@NonNull Call<com.example.agropulse.data.api.dto.FieldWeatherDto> call,
                                  @NonNull Throwable t) {
            }
        });
    }

    private void bindHeader() {
        Intent i = getIntent();
        String name = i.getStringExtra(EXTRA_FIELD_NAME);
        String crop = i.getStringExtra(EXTRA_CROP_NAME);
        String location = i.getStringExtra(EXTRA_LOCATION);
        double area = i.getDoubleExtra(EXTRA_AREA, 0);

        if (name != null) {
            binding.textFieldName.setText(name);
            binding.textTitle.setText(name);
        }
        binding.textCrop.setText(crop != null ? crop : getString(R.string.fields_crop_none));
        binding.textArea.setText(area > 0 ? String.format(Locale.US, "%.1f га", area).replace('.', ',') : "—");
        binding.textLocation.setText(location != null && !location.isBlank() ? location : "—");
        CropLogoLoader.load(cropId, binding.imageFieldLogo, R.drawable.ic_forecast_corn);
    }

    /** Оформительские агроклиматические показатели (методика Каюмова) — станут реальными в P2. */
    private void bindClimateDemo() {
        binding.textFar.setText("520 МДж/м²");
        binding.textFarEff.setText("1,45 %");
        binding.textSumTemp.setText("542 °C");
        binding.textPrecip.setText("6,2 мм");
        binding.textBioclimate.setText("9,2 т/га");

        binding.textMoistureReserve.setText("156 мм");
        binding.textWaterUse.setText("410 м³/т");
        binding.textPh.setText("6,3");

        // NPK / густота / листовая поверхность — вносит агроном (см. loadFieldAgroData).
        binding.textNpk.setText("—");
        binding.textDensity.setText("—");
        binding.textLeafArea.setText("—");
    }

    /** Реальные вносимые агрономом показатели (NPK, густота, листовая поверхность). */
    private void loadFieldAgroData() {
        ApiProvider.api().getFields().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<FieldDto>> call, @NonNull Response<List<FieldDto>> response) {
                FieldDto f = findField(response.body());
                if (f == null) {
                    return;
                }
                if (f.npkAvailable != null && !f.npkAvailable.isBlank()) {
                    binding.textNpk.setText(f.npkAvailable + " кг/га");
                }
                if (f.plantingDensity != null) {
                    binding.textDensity.setText(formatVal(f.plantingDensity) + " тыс. раст./га");
                }
                if (f.leafArea != null) {
                    binding.textLeafArea.setText(formatVal(f.leafArea));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<FieldDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void loadForecast() {
        if (cropId == null) {
            binding.textYield.setText("—");
            return;
        }
        ApiProvider.api().createForecast(fieldId, new ForecastRequestDto(cropId)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ForecastResponseDto> call, @NonNull Response<ForecastResponseDto> response) {
                ForecastResponseDto f = response.body();
                if (!response.isSuccessful() || f == null) {
                    return;
                }
                double y = f.yieldValue;
                binding.textYield.setText(formatVal(y));
                binding.textForecastHead.setText(formatVal(y) + " " + (f.unit != null ? f.unit : "т/га"));
                if (f.unit != null) {
                    binding.textYieldUnit.setText(f.unit);
                }
                // Реальные лимитирующие уровни (ПУ по ФАР / ДВУ по влаге / по питанию) из модели Каюмова.
                if (f.breakdown != null) {
                    binding.textLimFar.setText(formatVal(f.breakdown.radiationLimited) + " т/га");
                    binding.textLimWater.setText(formatVal(f.breakdown.moistureLimited) + " т/га");
                    binding.textLimNutr.setText(formatVal(f.breakdown.nutrientLimited) + " т/га");
                } else {
                    binding.textLimFar.setText(formatVal(y) + " т/га");
                    binding.textLimWater.setText(formatVal(y) + " т/га");
                    binding.textLimNutr.setText(formatVal(y) + " т/га");
                }
            }

            @Override
            public void onFailure(@NonNull Call<ForecastResponseDto> call, @NonNull Throwable t) {
            }
        });
    }

    private void loadStage() {
        binding.textStage.setText("—");
        ApiProvider.api().getObservations(fieldId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<ObservationResponseDto>> call, @NonNull Response<List<ObservationResponseDto>> response) {
                List<ObservationResponseDto> body = response.body();
                if (!response.isSuccessful() || body == null || body.isEmpty()) {
                    return;
                }
                ObservationResponseDto last = body.get(0);
                if (hasContent(last.growthStage)) {
                    binding.textStage.setText(last.growthStage);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ObservationResponseDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void loadHistory() {
        // дефолтный демонстрационный тренд (как на экране прогноза)
        float[] values = {4.2f, 4.9f, 5.6f, 6.2f, 6.6f, 6.8f};
        String[] weeks = {"20 апр", "27 апр", "4 мая", "11 мая", "18 мая", "25 мая"};
        String[] ranges = weeks;
        binding.chartHistory.setUnit("т/га");
        binding.chartHistory.setData(values, weeks, ranges);

        String[] comments = {
                "Начало вегетации", "Достаточно влаги", "Оптимальные условия",
                "Продолжается рост", "Продолжается рост", "Текущий прогноз"};
        binding.containerHistory.removeAllViews();
        for (int i = values.length - 1; i >= 0; i--) {
            addHistoryRow(weeks[i] + ".2026", formatVal(values[i]) + " т/га", comments[i]);
        }
    }

    private void addHistoryRow(String date, String value, String comment) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.addView(makeCell(date, 1.1f, R.color.text_muted, false));
        row.addView(makeCell(value, 1f, R.color.text_primary, true));
        row.addView(makeCell(comment, 1.6f, R.color.text_muted, false));
        binding.containerHistory.addView(row);
    }

    private TextView makeCell(String text, float weight, int colorRes, boolean bold) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        tv.setLayoutParams(lp);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(getColor(colorRes));
        if (bold) {
            tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return tv;
    }

    private void loadOperations() {
        ApiProvider.api().getOperations(fieldId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<OperationResponseDto>> call, @NonNull Response<List<OperationResponseDto>> response) {
                List<OperationResponseDto> body = response.body();
                binding.containerOperations.removeAllViews();
                if (!response.isSuccessful() || body == null || body.isEmpty()) {
                    binding.textOperationsEmpty.setVisibility(View.VISIBLE);
                    return;
                }
                binding.textOperationsEmpty.setVisibility(View.GONE);
                int limit = Math.min(body.size(), 5);
                for (int i = 0; i < limit; i++) {
                    addOperationRow(body.get(i));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<OperationResponseDto>> call, @NonNull Throwable t) {
                binding.textOperationsEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void addOperationRow(OperationResponseDto op) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        ImageView icon = new ImageView(this);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        icon.setImageResource(iconForOperation(op.operationType));
        row.addView(icon);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        col.setLayoutParams(colLp);

        TextView title = new TextView(this);
        title.setText(op.operationType != null ? op.operationType : "Операция");
        title.setTextColor(getColor(R.color.text_primary));
        title.setTextSize(14);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        col.addView(title);

        StringBuilder sub = new StringBuilder();
        if (op.productName != null) sub.append(op.productName);
        if (op.dose != null) {
            if (sub.length() > 0) sub.append(" — ");
            sub.append(String.format(Locale.US, "%.0f", op.dose));
            if (op.doseUnit != null) sub.append(" ").append(op.doseUnit);
        }
        if (sub.length() > 0) {
            TextView subtitle = new TextView(this);
            subtitle.setText(sub.toString());
            subtitle.setTextColor(getColor(R.color.text_muted));
            subtitle.setTextSize(12);
            col.addView(subtitle);
        }
        row.addView(col);

        TextView date = new TextView(this);
        date.setText(formatDate(op.operationDate));
        date.setTextColor(getColor(R.color.text_muted));
        date.setTextSize(12);
        row.addView(date);

        binding.containerOperations.addView(row);
    }

    private int iconForOperation(String type) {
        if (type == null) return R.drawable.ic_fd_monitor;
        String t = type.toLowerCase(Locale.ROOT);
        if (t.contains("полив") || t.contains("ороше")) return R.drawable.ic_fd_irrigation;
        if (t.contains("подкорм") || t.contains("удобр")) return R.drawable.ic_fd_fertilize;
        if (t.contains("обраб") || t.contains("пестиц") || t.contains("гербиц")) return R.drawable.ic_fd_npk;
        return R.drawable.ic_fd_monitor;
    }

    private void openForecast() {
        Intent i = new Intent(this, com.example.agropulse.feature.forecasts.ForecastActivity.class);
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_FIELD_ID, fieldId);
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_CROP_ID, cropId);
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_FIELD_NAME,
                getIntent().getStringExtra(EXTRA_FIELD_NAME));
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_CROP_NAME,
                getIntent().getStringExtra(EXTRA_CROP_NAME));
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_LOCATION,
                getIntent().getStringExtra(EXTRA_LOCATION));
        i.putExtra(com.example.agropulse.feature.forecasts.ForecastActivity.EXTRA_AREA,
                getIntent().getDoubleExtra(EXTRA_AREA, 0));
        startActivity(i);
    }

    private void editField() {
        if (fieldId == null) {
            return;
        }
        ApiProvider.api().getFields().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<FieldDto>> call, @NonNull Response<List<FieldDto>> response) {
                List<FieldDto> body = response.body();
                if (body == null) {
                    return;
                }
                for (FieldDto f : body) {
                    if (f.id != null && f.id.equals(fieldId)) {
                        FieldDialog.show(FieldDetailActivity.this, f, () -> recreate());
                        return;
                    }
                }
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

    /** Есть ли осмысленный текст (отсекает мусор вроде «???????»). */
    private boolean hasContent(String s) {
        return s != null && !s.contains("?") && s.chars().anyMatch(Character::isLetterOrDigit);
    }

    private String formatVal(double v) {
        return String.format(Locale.US, "%.1f", v).replace('.', ',');
    }

    private String formatDate(String iso) {
        if (iso == null || iso.length() < 10) {
            return "";
        }
        String[] p = iso.substring(0, 10).split("-");
        return p.length == 3 ? p[2] + "." + p[1] + "." + p[0] : iso.substring(0, 10);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
