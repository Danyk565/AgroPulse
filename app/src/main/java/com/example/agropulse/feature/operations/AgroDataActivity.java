package com.example.agropulse.feature.operations;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.OperationRequestDto;
import com.example.agropulse.data.api.dto.OperationResponseDto;
import com.example.agropulse.databinding.ActivityAgroDataBinding;
import com.example.agropulse.feature.observations.ObservationHistoryAdapter;
import com.example.agropulse.feature.observations.ObservationListItem;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Ввод и история агротехнических мероприятий по полю (spec FR-024). */
public class AgroDataActivity extends AppCompatActivity {

    public static final String EXTRA_FIELD_ID = "extra_field_id";
    public static final String EXTRA_CROP_ID = "extra_crop_id";
    public static final String EXTRA_FIELD_NAME = "extra_field_name";
    public static final String EXTRA_CROP_NAME = "extra_crop_name";

    private static final String[] TYPES = {
            "Внесение удобрений", "Орошение", "Обработка пестицидами", "Другое мероприятие"};

    private ActivityAgroDataBinding binding;
    private String fieldId;
    private String cropId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAgroDataBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fieldId = getIntent().getStringExtra(EXTRA_FIELD_ID);
        cropId = getIntent().getStringExtra(EXTRA_CROP_ID);
        String fieldName = getIntent().getStringExtra(EXTRA_FIELD_NAME);
        String cropName = getIntent().getStringExtra(EXTRA_CROP_NAME);
        binding.textFieldSubtitle.setText(cropName != null ? fieldName + " • " + cropName : fieldName);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.recyclerOperations.setLayoutManager(new LinearLayoutManager(this));
        binding.dropdownOperationType.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, TYPES));
        binding.dropdownOperationType.setText(TYPES[0], false);
        binding.btnSaveOperation.setOnClickListener(v -> save());

        ApiProvider.ensureSession(this);
        loadHistory();
    }

    private void loadHistory() {
        if (fieldId == null) {
            return;
        }
        ApiProvider.api().getOperations(fieldId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<OperationResponseDto>> call,
                                   @NonNull Response<List<OperationResponseDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    render(response.body());
                } else {
                    Toast.makeText(AgroDataActivity.this, R.string.agro_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<OperationResponseDto>> call, @NonNull Throwable t) {
                Toast.makeText(AgroDataActivity.this, R.string.agro_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void render(List<OperationResponseDto> data) {
        List<ObservationListItem> items = new ArrayList<>();
        for (OperationResponseDto o : data) {
            items.add(new ObservationListItem(
                    formatDate(o.operationDate), Labels.operationRu(o.operationType), summary(o)));
        }
        binding.recyclerOperations.setAdapter(new ObservationHistoryAdapter(items));
        binding.textOperationsEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String summary(OperationResponseDto o) {
        StringBuilder sb = new StringBuilder();
        if (o.productName != null && !o.productName.isBlank()) {
            sb.append(o.productName);
        }
        if (o.dose != null) {
            if (sb.length() > 0) {
                sb.append(" — ");
            }
            sb.append(o.dose);
            if (o.doseUnit != null && !o.doseUnit.isBlank()) {
                sb.append(" ").append(o.doseUnit);
            }
        }
        if (o.method != null && !o.method.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Способ: ").append(o.method);
        }
        if (o.notes != null && !o.notes.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(o.notes);
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }

    private void save() {
        if (cropId == null) {
            Toast.makeText(this, R.string.agro_save_error, Toast.LENGTH_LONG).show();
            return;
        }
        String typeRu = text(binding.dropdownOperationType);
        if (typeRu.isEmpty()) {
            binding.dropdownOperationType.setError(getString(R.string.agro_type_hint));
            return;
        }
        Double dose = null;
        String doseText = text(binding.inputDose);
        if (!doseText.isEmpty()) {
            try {
                dose = Double.parseDouble(doseText.replace(',', '.'));
            } catch (NumberFormatException ignored) {
                // оставим null
            }
        }

        OperationRequestDto req = new OperationRequestDto(
                cropId, Labels.operationCode(typeRu),
                nullIfBlank(text(binding.inputProduct)), dose,
                nullIfBlank(text(binding.inputDoseUnit)),
                nullIfBlank(text(binding.inputMethod)),
                nullIfBlank(text(binding.inputAgroNotes)));

        binding.btnSaveOperation.setEnabled(false);
        ApiProvider.api().createOperation(fieldId, req).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<OperationResponseDto> call,
                                   @NonNull Response<OperationResponseDto> response) {
                binding.btnSaveOperation.setEnabled(true);
                if (response.isSuccessful()) {
                    clearForm();
                    Toast.makeText(AgroDataActivity.this, R.string.agro_saved, Toast.LENGTH_SHORT).show();
                    loadHistory();
                } else if (response.code() == 409) {
                    Toast.makeText(AgroDataActivity.this, R.string.agro_no_assignment, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(AgroDataActivity.this, R.string.agro_save_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<OperationResponseDto> call, @NonNull Throwable t) {
                binding.btnSaveOperation.setEnabled(true);
                Toast.makeText(AgroDataActivity.this, R.string.agro_save_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void clearForm() {
        binding.inputProduct.setText("");
        binding.inputDose.setText("");
        binding.inputDoseUnit.setText("");
        binding.inputMethod.setText("");
        binding.inputAgroNotes.setText("");
    }

    private String formatDate(String iso) {
        if (iso == null || iso.length() < 10) {
            return iso == null ? "" : iso;
        }
        String[] p = iso.substring(0, 10).split("-");
        return p.length == 3 ? p[2] + "." + p[1] + "." + p[0] : iso;
    }

    private String text(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
