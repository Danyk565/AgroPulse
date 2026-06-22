package com.example.agropulse.feature.fields;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.databinding.ActivityFieldsBinding;
import com.example.agropulse.feature.crops.CropsActivity;
import com.example.agropulse.feature.forecasts.ForecastActivity;
import com.example.agropulse.util.BottomNavHelper;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Список полей агронома ({@code GET /v1/fields}); по нажатию открывается прогноз по полю. */
public class FieldsActivity extends AppCompatActivity {

    private ActivityFieldsBinding binding;
    private FieldSelectAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFieldsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnCrops.setOnClickListener(v -> startActivity(new Intent(this, CropsActivity.class)));
        adapter = new FieldSelectAdapter(
                this::openForecast,
                () -> FieldDialog.show(this, null, this::loadFields));
        binding.recyclerFields.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerFields.setAdapter(adapter);

        setupBottomNav();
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
        Intent intent = new Intent(this, FieldDetailActivity.class);
        intent.putExtra(FieldDetailActivity.EXTRA_FIELD_ID, field.id);
        intent.putExtra(FieldDetailActivity.EXTRA_CROP_ID, field.cropId);
        intent.putExtra(FieldDetailActivity.EXTRA_FIELD_NAME, field.name);
        intent.putExtra(FieldDetailActivity.EXTRA_CROP_NAME, field.cropName);
        intent.putExtra(FieldDetailActivity.EXTRA_LOCATION, field.locationLabel);
        intent.putExtra(FieldDetailActivity.EXTRA_AREA, field.area);
        startActivity(intent);
    }

    private void showLoading() {
        binding.progressFields.setVisibility(View.VISIBLE);
        binding.textFieldsMessage.setVisibility(View.GONE);
        binding.recyclerFields.setVisibility(View.GONE);
    }

    private void showList() {
        binding.progressFields.setVisibility(View.GONE);
        binding.textFieldsMessage.setVisibility(View.GONE);
        binding.recyclerFields.setVisibility(View.VISIBLE);
    }

    private void showMessage(String message) {
        binding.progressFields.setVisibility(View.GONE);
        binding.recyclerFields.setVisibility(View.GONE);
        binding.textFieldsMessage.setText(message);
        binding.textFieldsMessage.setVisibility(View.VISIBLE);
    }

    private void setupBottomNav() {
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_fields);
    }
}
