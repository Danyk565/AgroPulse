package com.example.agropulse.feature.fields;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.CropDto;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.data.api.dto.FieldRequestDto;
import com.example.agropulse.databinding.DialogFieldBinding;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Диалог создания/редактирования поля (название, культура, координаты, площадь, тип почвы).
 * Переиспользуется на экранах «Поля» и «Прогноз». {@code field == null} — создание нового поля.
 */
public final class FieldDialog {

    /** Вызывается после успешного сохранения/удаления — чтобы экран обновил данные. */
    public interface OnChanged {
        void onChanged();
    }

    private FieldDialog() {
    }

    public static void show(AppCompatActivity activity, FieldDto field, OnChanged onChanged) {
        DialogFieldBinding d = DialogFieldBinding.inflate(LayoutInflater.from(activity));
        AlertDialog dialog = new AlertDialog.Builder(activity).setView(d.getRoot()).create();

        final String[] selectedCropId = { field != null ? field.cropId : null };
        setupCropDropdown(activity, d, field, selectedCropId);

        if (field != null) {
            d.textDialogTitle.setText(R.string.fields_edit_title);
            d.inputFieldName.setText(field.name);
            d.inputFieldLocation.setText(field.locationLabel);
            d.inputFieldArea.setText(field.area > 0 ? String.valueOf(field.area) : "");
            d.inputFieldSoil.setText(field.soilType);
            if (field.latitude != null) {
                d.inputFieldLat.setText(String.valueOf(field.latitude));
            }
            if (field.longitude != null) {
                d.inputFieldLon.setText(String.valueOf(field.longitude));
            }
            d.inputFieldNpk.setText(field.npkAvailable);
            if (field.plantingDensity != null) {
                d.inputFieldDensity.setText(String.valueOf(field.plantingDensity));
            }
            if (field.leafArea != null) {
                d.inputFieldLeafArea.setText(String.valueOf(field.leafArea));
            }
            d.btnDeleteField.setVisibility(View.VISIBLE);
            d.btnDeleteField.setOnClickListener(v -> deleteField(activity, field.id, dialog, onChanged));
        }

        d.btnCancelField.setOnClickListener(v -> dialog.dismiss());
        d.btnSaveField.setOnClickListener(v -> {
            String name = text(d.inputFieldName);
            Double area = parseDouble(text(d.inputFieldArea));
            if (name.isEmpty()) {
                d.inputFieldName.setError(activity.getString(R.string.field_name_hint));
                return;
            }
            if (area == null || area <= 0) {
                d.inputFieldArea.setError(activity.getString(R.string.field_area_hint));
                return;
            }
            FieldRequestDto req = new FieldRequestDto(
                    name, emptyToNull(text(d.inputFieldLocation)), area,
                    emptyToNull(text(d.inputFieldSoil)),
                    parseDouble(text(d.inputFieldLat)), parseDouble(text(d.inputFieldLon)),
                    selectedCropId[0],
                    emptyToNull(text(d.inputFieldNpk)),
                    parseDouble(text(d.inputFieldDensity)),
                    parseDouble(text(d.inputFieldLeafArea)));
            d.btnSaveField.setEnabled(false);
            Call<FieldDto> call = field == null
                    ? ApiProvider.api().createField(req)
                    : ApiProvider.api().updateField(field.id, req);
            call.enqueue(new Callback<>() {
                @Override
                public void onResponse(@NonNull Call<FieldDto> call, @NonNull Response<FieldDto> response) {
                    if (response.isSuccessful()) {
                        dialog.dismiss();
                        if (onChanged != null) {
                            onChanged.onChanged();
                        }
                    } else {
                        Toast.makeText(activity, R.string.fields_save_error, Toast.LENGTH_LONG).show();
                        d.btnSaveField.setEnabled(true);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<FieldDto> call, @NonNull Throwable t) {
                    Toast.makeText(activity, R.string.fields_save_error, Toast.LENGTH_LONG).show();
                    d.btnSaveField.setEnabled(true);
                }
            });
        });

        dialog.show();
    }

    /** Подгружает список культур в выпадающий список диалога и запоминает выбранный id. */
    private static void setupCropDropdown(
            AppCompatActivity activity, DialogFieldBinding d, FieldDto field, String[] selectedCropId) {
        if (field != null && field.cropName != null) {
            d.inputFieldCrop.setText(field.cropName, false);
        }
        ApiProvider.api().getCrops().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<CropDto>> call, @NonNull Response<List<CropDto>> response) {
                List<CropDto> body = response.body();
                if (!response.isSuccessful() || body == null) {
                    return;
                }
                List<CropDto> crops = new ArrayList<>();
                List<String> names = new ArrayList<>();
                for (CropDto c : body) {
                    if (c.status != null && c.status.equalsIgnoreCase("DELETED")) {
                        continue;
                    }
                    crops.add(c);
                    names.add(c.name);
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        activity, android.R.layout.simple_list_item_1, names);
                d.inputFieldCrop.setAdapter(adapter);
                d.inputFieldCrop.setOnItemClickListener((parent, view, position, id) ->
                        selectedCropId[0] = crops.get(position).id);
            }

            @Override
            public void onFailure(@NonNull Call<List<CropDto>> call, @NonNull Throwable t) {
                // без списка культур поле всё равно можно сохранить (культура не обязательна)
            }
        });
    }

    private static void deleteField(
            AppCompatActivity activity, String id, AlertDialog dialog, OnChanged onChanged) {
        ApiProvider.api().deleteField(id).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    dialog.dismiss();
                    Toast.makeText(activity, R.string.fields_deleted, Toast.LENGTH_SHORT).show();
                    if (onChanged != null) {
                        onChanged.onChanged();
                    }
                } else {
                    Toast.makeText(activity, R.string.fields_delete_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                Toast.makeText(activity, R.string.fields_delete_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static Double parseDouble(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }
}
