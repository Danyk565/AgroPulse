package com.example.agropulse.feature.observations;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.ObservationRequestDto;
import com.example.agropulse.data.api.dto.ObservationResponseDto;
import com.example.agropulse.databinding.ActivityObservationsBinding;
import com.example.agropulse.feature.operations.AgroDataActivity;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Ввод полевых наблюдений и история по полю (spec User Story 1, FR-005..FR-007). */
public class ObservationsActivity extends AppCompatActivity {

    public static final String EXTRA_FIELD_ID = "extra_field_id";
    public static final String EXTRA_CROP_ID = "extra_crop_id";
    public static final String EXTRA_FIELD_NAME = "extra_field_name";
    public static final String EXTRA_CROP_NAME = "extra_crop_name";

    private ActivityObservationsBinding binding;
    private String fieldId;
    private String cropId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityObservationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fieldId = getIntent().getStringExtra(EXTRA_FIELD_ID);
        cropId = getIntent().getStringExtra(EXTRA_CROP_ID);
        String fieldName = getIntent().getStringExtra(EXTRA_FIELD_NAME);
        String cropName = getIntent().getStringExtra(EXTRA_CROP_NAME);
        binding.textFieldSubtitle.setText(
                cropName != null ? fieldName + " • " + cropName : fieldName);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnAgroData.setOnClickListener(v -> openAgroData(fieldName, cropName));
        binding.recyclerObservations.setLayoutManager(new LinearLayoutManager(this));
        binding.btnSaveObservation.setOnClickListener(v -> save());

        ApiProvider.ensureSession(this);
        loadHistory();
    }

    private void openAgroData(String fieldName, String cropName) {
        Intent intent = new Intent(this, AgroDataActivity.class);
        intent.putExtra(AgroDataActivity.EXTRA_FIELD_ID, fieldId);
        intent.putExtra(AgroDataActivity.EXTRA_CROP_ID, cropId);
        intent.putExtra(AgroDataActivity.EXTRA_FIELD_NAME, fieldName);
        intent.putExtra(AgroDataActivity.EXTRA_CROP_NAME, cropName);
        startActivity(intent);
    }

    private void loadHistory() {
        if (fieldId == null) {
            return;
        }
        ApiProvider.api().getObservations(fieldId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<ObservationResponseDto>> call,
                                   @NonNull Response<List<ObservationResponseDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    render(response.body());
                } else {
                    Toast.makeText(ObservationsActivity.this, R.string.observations_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ObservationResponseDto>> call, @NonNull Throwable t) {
                Toast.makeText(ObservationsActivity.this, R.string.observations_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void render(List<ObservationResponseDto> data) {
        List<ObservationListItem> items = new ArrayList<>();
        for (ObservationResponseDto o : data) {
            items.add(new ObservationListItem(
                    Labels.formatDateTime(o.observedAt),
                    o.cropName != null ? o.cropName : getString(R.string.observations_screen_title),
                    summary(o)));
        }
        binding.recyclerObservations.setAdapter(new ObservationHistoryAdapter(items));
        binding.textObservationsEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String summary(ObservationResponseDto o) {
        StringBuilder sb = new StringBuilder();
        sb.append("Фаза: ").append(o.growthStage);
        if (o.plantHeight != null) {
            sb.append(" • Высота ").append(o.plantHeight).append(" см");
        }
        if (o.leafCondition != null && !o.leafCondition.isBlank()) {
            sb.append("\nЛиства: ").append(o.leafCondition);
        }
        if (o.soilCondition != null && !o.soilCondition.isBlank()) {
            sb.append("\nПочва: ").append(o.soilCondition);
        }
        if (o.notes != null && !o.notes.isBlank()) {
            sb.append("\n").append(o.notes);
        }
        return sb.toString();
    }

    private void save() {
        String growthStage = text(binding.inputGrowthStage);
        if (growthStage.isEmpty()) {
            binding.inputGrowthStage.setError(getString(R.string.observations_growth_stage_hint));
            return;
        }
        if (cropId == null) {
            Toast.makeText(this, R.string.observations_save_error, Toast.LENGTH_LONG).show();
            return;
        }

        Double plantHeight = null;
        String heightText = text(binding.inputPlantHeight);
        if (!heightText.isEmpty()) {
            try {
                plantHeight = Double.parseDouble(heightText.replace(',', '.'));
            } catch (NumberFormatException ignored) {
                // оставим null
            }
        }

        ObservationRequestDto req = new ObservationRequestDto(
                cropId, growthStage, plantHeight,
                nullIfBlank(text(binding.inputLeaf)),
                nullIfBlank(text(binding.inputSoil)),
                nullIfBlank(text(binding.inputNotes)));

        binding.btnSaveObservation.setEnabled(false);
        ApiProvider.api().createObservation(fieldId, req).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ObservationResponseDto> call,
                                   @NonNull Response<ObservationResponseDto> response) {
                binding.btnSaveObservation.setEnabled(true);
                if (response.isSuccessful()) {
                    clearForm();
                    Toast.makeText(ObservationsActivity.this, R.string.observations_saved, Toast.LENGTH_SHORT).show();
                    loadHistory();
                } else {
                    Toast.makeText(ObservationsActivity.this, R.string.observations_save_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ObservationResponseDto> call, @NonNull Throwable t) {
                binding.btnSaveObservation.setEnabled(true);
                Toast.makeText(ObservationsActivity.this, R.string.observations_save_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void clearForm() {
        binding.inputGrowthStage.setText("");
        binding.inputPlantHeight.setText("");
        binding.inputLeaf.setText("");
        binding.inputSoil.setText("");
        binding.inputNotes.setText("");
    }

    private String text(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
