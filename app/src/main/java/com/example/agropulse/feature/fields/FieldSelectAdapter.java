package com.example.agropulse.feature.fields;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.databinding.ItemFieldAddBinding;
import com.example.agropulse.databinding.ItemFieldSelectBinding;

import java.util.ArrayList;
import java.util.List;

/** Список полей агронома + карточка «Добавить поле» в конце. */
public class FieldSelectAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_FIELD = 0;
    private static final int TYPE_ADD = 1;

    public interface OnFieldClick {
        void onClick(FieldDto field);
    }

    public interface OnAdd {
        void onAdd();
    }

    private final List<FieldDto> items = new ArrayList<>();
    private final OnFieldClick listener;
    private final OnAdd addListener;
    private final boolean showAdd;

    public FieldSelectAdapter(OnFieldClick listener, OnAdd addListener) {
        this.listener = listener;
        this.addListener = addListener;
        this.showAdd = true;
    }

    /** Без карточки «Добавить» — например, для списка прогнозов по полям. */
    public FieldSelectAdapter(OnFieldClick listener) {
        this.listener = listener;
        this.addListener = null;
        this.showAdd = false;
    }

    public void setItems(List<FieldDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size() + (showAdd ? 1 : 0);
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_FIELD : TYPE_ADD;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADD) {
            return new AddViewHolder(ItemFieldAddBinding.inflate(inflater, parent, false));
        }
        return new FieldViewHolder(ItemFieldSelectBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof FieldViewHolder) {
            ((FieldViewHolder) holder).bind(items.get(position), listener);
        } else if (holder instanceof AddViewHolder) {
            ((AddViewHolder) holder).binding.getRoot().setOnClickListener(v -> addListener.onAdd());
        }
    }

    static class AddViewHolder extends RecyclerView.ViewHolder {
        final ItemFieldAddBinding binding;

        AddViewHolder(ItemFieldAddBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class FieldViewHolder extends RecyclerView.ViewHolder {
        private final ItemFieldSelectBinding binding;

        FieldViewHolder(ItemFieldSelectBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(FieldDto field, OnFieldClick listener) {
            binding.textFieldName.setText(field.name);
            binding.textFieldLocation.setText(field.locationLabel != null ? field.locationLabel : "—");
            binding.textFieldCrop.setText(field.cropName != null ? field.cropName
                    : binding.getRoot().getContext().getString(R.string.fields_crop_none));
            binding.textFieldArea.setText(
                    binding.getRoot().getContext().getString(R.string.fields_area_format, field.area));
            CropLogoLoader.load(field.cropId, binding.imageCropLogo, R.drawable.ic_forecast_corn);
            binding.getRoot().setOnClickListener(v -> listener.onClick(field));
        }
    }
}
