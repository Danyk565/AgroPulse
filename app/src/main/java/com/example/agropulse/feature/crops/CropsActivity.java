package com.example.agropulse.feature.crops;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.CropDto;
import com.example.agropulse.data.api.dto.CropRequestDto;
import com.example.agropulse.databinding.ActivityCropsBinding;
import com.example.agropulse.databinding.DialogCropBinding;
import com.example.agropulse.util.Labels;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Справочник культур (CRUD). Раздел внутри «Поля» (spec FR-022). */
public class CropsActivity extends AppCompatActivity {

    private static final String[] SEASONS = {"—", "Озимая", "Яровая"};
    private static final String[] LOGO_CODES = {
            "", "wheat", "sunflower", "corn", "potato", "tomato", "sugar_beet", "rice", "soybean"};
    private static final String[] LOGO_TITLES = {
            "— нет —", "Пшеница", "Подсолнечник", "Кукуруза", "Картофель", "Томат", "Сахарная свёкла", "Рис", "Соя"};

    private ActivityCropsBinding binding;
    private CropsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCropsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        adapter = new CropsAdapter(this::showEditDialog, () -> showEditDialog(null));
        binding.recyclerCrops.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerCrops.setAdapter(adapter);

        ApiProvider.ensureSession(this);
        loadCrops();
    }

    private void loadCrops() {
        ApiProvider.api().getCrops().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<CropDto>> call, @NonNull Response<List<CropDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    binding.textCropsEmpty.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    toast(R.string.crops_load_error);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<CropDto>> call, @NonNull Throwable t) {
                toast(R.string.crops_load_error);
            }
        });
    }

    private void showEditDialog(CropDto crop) {
        DialogCropBinding d = DialogCropBinding.inflate(LayoutInflater.from(this));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(d.getRoot()).create();

        d.dropdownCropSeason.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, SEASONS));
        d.dropdownCropLogo.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, LOGO_TITLES));

        if (crop != null) {
            d.textDialogTitle.setText(R.string.crops_edit_title);
            d.inputCropName.setText(crop.name);
            d.inputCropVariety.setText(crop.variety);
            String season = Labels.seasonRu(crop.seasonality);
            d.dropdownCropSeason.setText(season == null || season.isBlank() ? "—" : season, false);
            d.dropdownCropLogo.setText(logoTitle(crop.logoCode), false);
            d.btnDeleteCrop.setVisibility(View.VISIBLE);
            d.btnDeleteCrop.setOnClickListener(v -> deleteCrop(crop.id, dialog));
        } else {
            d.dropdownCropSeason.setText("—", false);
            d.dropdownCropLogo.setText(LOGO_TITLES[0], false);
        }

        d.btnCancelCrop.setOnClickListener(v -> dialog.dismiss());
        d.btnSaveCrop.setOnClickListener(v -> {
            String name = text(d.inputCropName);
            if (name.isEmpty()) {
                d.inputCropName.setError(getString(R.string.crop_name_hint));
                return;
            }
            CropRequestDto req = new CropRequestDto(
                    name,
                    emptyToNull(text(d.inputCropVariety)),
                    Labels.seasonCode(text(d.dropdownCropSeason)),
                    logoCode(text(d.dropdownCropLogo)));
            d.btnSaveCrop.setEnabled(false);
            Call<CropDto> call = crop == null
                    ? ApiProvider.api().createCrop(req)
                    : ApiProvider.api().updateCrop(crop.id, req);
            call.enqueue(new Callback<>() {
                @Override
                public void onResponse(@NonNull Call<CropDto> call, @NonNull Response<CropDto> response) {
                    if (response.isSuccessful()) {
                        dialog.dismiss();
                        loadCrops();
                    } else {
                        toast(R.string.crops_save_error);
                        d.btnSaveCrop.setEnabled(true);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<CropDto> call, @NonNull Throwable t) {
                    toast(R.string.crops_save_error);
                    d.btnSaveCrop.setEnabled(true);
                }
            });
        });

        dialog.show();
    }

    private void deleteCrop(String id, AlertDialog dialog) {
        ApiProvider.api().deleteCrop(id).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    dialog.dismiss();
                    toast(R.string.crops_deleted);
                    loadCrops();
                } else {
                    toast(R.string.crops_delete_error);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                toast(R.string.crops_delete_error);
            }
        });
    }

    private String logoTitle(String code) {
        if (code == null) {
            return LOGO_TITLES[0];
        }
        for (int i = 0; i < LOGO_CODES.length; i++) {
            if (LOGO_CODES[i].equalsIgnoreCase(code)) {
                return LOGO_TITLES[i];
            }
        }
        return LOGO_TITLES[0];
    }

    private String logoCode(String title) {
        for (int i = 0; i < LOGO_TITLES.length; i++) {
            if (LOGO_TITLES[i].equals(title)) {
                return LOGO_CODES[i].isEmpty() ? null : LOGO_CODES[i];
            }
        }
        return null;
    }

    private String text(android.widget.TextView field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    private void toast(int res) {
        Toast.makeText(this, res, Toast.LENGTH_LONG).show();
    }
}
