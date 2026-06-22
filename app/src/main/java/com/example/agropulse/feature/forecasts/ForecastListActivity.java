package com.example.agropulse.feature.forecasts;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.databinding.ActivityForecastListBinding;
import com.example.agropulse.util.BottomNavHelper;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Вкладка «Прогнозы»: список полей агронома; по нажатию открывается прогноз по выбранному полю.
 */
public class ForecastListActivity extends AppCompatActivity {

    private ActivityForecastListBinding binding;
    private ForecastCardAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForecastListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adapter = new ForecastCardAdapter(this::openForecast);
        binding.recyclerForecasts.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerForecasts.setAdapter(adapter);

        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_forecast);
        loadFields();
    }

    private void loadFields() {
        ApiProvider.ensureSession(this);
        showLoading();
        ApiProvider.api().getFields().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<FieldDto>> call, @NonNull Response<List<FieldDto>> response) {
                List<FieldDto> body = response.body();
                if (response.isSuccessful() && body != null) {
                    if (body.isEmpty()) {
                        showMessage(getString(R.string.fields_empty));
                    } else {
                        adapter.setItems(body);
                        showList();
                    }
                } else {
                    showMessage(getString(R.string.fields_load_error));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<FieldDto>> call, @NonNull Throwable t) {
                showMessage(getString(R.string.fields_load_error));
            }
        });
    }

    private void openForecast(FieldDto field) {
        Intent intent = new Intent(this, ForecastActivity.class);
        intent.putExtra(ForecastActivity.EXTRA_FIELD_ID, field.id);
        intent.putExtra(ForecastActivity.EXTRA_CROP_ID, field.cropId);
        intent.putExtra(ForecastActivity.EXTRA_FIELD_NAME, field.name);
        intent.putExtra(ForecastActivity.EXTRA_CROP_NAME, field.cropName);
        intent.putExtra(ForecastActivity.EXTRA_LOCATION, field.locationLabel);
        intent.putExtra(ForecastActivity.EXTRA_AREA, field.area);
        startActivity(intent);
    }

    private void showLoading() {
        binding.progressForecasts.setVisibility(View.VISIBLE);
        binding.textForecastsMessage.setVisibility(View.GONE);
        binding.recyclerForecasts.setVisibility(View.GONE);
    }

    private void showList() {
        binding.progressForecasts.setVisibility(View.GONE);
        binding.textForecastsMessage.setVisibility(View.GONE);
        binding.recyclerForecasts.setVisibility(View.VISIBLE);
    }

    private void showMessage(String message) {
        binding.progressForecasts.setVisibility(View.GONE);
        binding.recyclerForecasts.setVisibility(View.GONE);
        binding.textForecastsMessage.setText(message);
        binding.textForecastsMessage.setVisibility(View.VISIBLE);
    }
}
