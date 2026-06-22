package com.example.agropulse.feature.forecasts;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.databinding.ItemForecastCardBinding;

import java.util.ArrayList;
import java.util.List;

/** Карточки раздела «Прогнозы»: «Прогноз №N» + поле + культура. Отличаются от карточек полей. */
public class ForecastCardAdapter extends RecyclerView.Adapter<ForecastCardAdapter.VH> {

    public interface OnClick {
        void onClick(FieldDto field);
    }

    private final List<FieldDto> items = new ArrayList<>();
    private final OnClick listener;

    public ForecastCardAdapter(OnClick listener) {
        this.listener = listener;
    }

    public void setItems(List<FieldDto> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemForecastCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.bind(items.get(position), position + 1, listener);
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ItemForecastCardBinding b;

        VH(ItemForecastCardBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(FieldDto field, int number, OnClick listener) {
            b.textForecastNo.setText("Прогноз №" + number);
            b.textFieldName.setText(field.name);
            b.textCropName.setText(field.cropName != null ? field.cropName
                    : b.getRoot().getContext().getString(R.string.fields_crop_none));
            b.textArea.setText(b.getRoot().getContext().getString(R.string.fields_area_format, field.area));
            CropLogoLoader.load(field.cropId, b.imageCropLogo, R.drawable.ic_forecast_corn);
            b.getRoot().setOnClickListener(v -> listener.onClick(field));
        }
    }
}
