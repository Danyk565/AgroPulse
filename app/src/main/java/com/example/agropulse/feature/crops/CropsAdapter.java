package com.example.agropulse.feature.crops;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.data.CropLogoLoader;
import com.example.agropulse.data.api.dto.CropDto;
import com.example.agropulse.databinding.ItemAddCardBinding;
import com.example.agropulse.databinding.ItemCropBinding;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

public class CropsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_CROP = 0;
    private static final int TYPE_ADD = 1;

    public interface OnCropClick {
        void onClick(CropDto crop);
    }

    public interface OnAdd {
        void onAdd();
    }

    private final List<CropDto> items = new ArrayList<>();
    private final OnCropClick listener;
    private final OnAdd addListener;

    public CropsAdapter(OnCropClick listener, OnAdd addListener) {
        this.listener = listener;
        this.addListener = addListener;
    }

    public void setItems(List<CropDto> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size() + 1;
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_CROP : TYPE_ADD;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADD) {
            return new AddVH(ItemAddCardBinding.inflate(inflater, parent, false));
        }
        return new VH(ItemCropBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof VH) {
            ((VH) holder).bind(items.get(position), listener);
        } else if (holder instanceof AddVH) {
            AddVH add = (AddVH) holder;
            add.b.textAddCard.setText(R.string.crops_add_card);
            add.b.getRoot().setOnClickListener(v -> addListener.onAdd());
        }
    }

    static class AddVH extends RecyclerView.ViewHolder {
        final ItemAddCardBinding b;

        AddVH(ItemAddCardBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ItemCropBinding b;

        VH(ItemCropBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(CropDto crop, OnCropClick listener) {
            b.textCropName.setText(crop.name);

            StringBuilder sub = new StringBuilder();
            if (crop.variety != null && !crop.variety.isBlank()) {
                sub.append(crop.variety);
            }
            String season = Labels.seasonRu(crop.seasonality);
            if (season != null && !season.isBlank()) {
                if (sub.length() > 0) {
                    sub.append(" • ");
                }
                sub.append(season);
            }
            b.textCropSubtitle.setText(sub.toString());

            CropLogoLoader.load(crop.id, b.imageCropLogo, R.drawable.ic_forecast_corn);
            b.getRoot().setOnClickListener(v -> listener.onClick(crop));
        }
    }
}
