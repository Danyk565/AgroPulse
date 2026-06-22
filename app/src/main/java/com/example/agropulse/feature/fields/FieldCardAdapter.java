package com.example.agropulse.feature.fields;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.databinding.ItemFieldCardBinding;

import java.util.List;

public class FieldCardAdapter extends RecyclerView.Adapter<FieldCardAdapter.FieldViewHolder> {

    private final List<FieldCardItem> items;

    public FieldCardAdapter(List<FieldCardItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public FieldViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemFieldCardBinding binding = ItemFieldCardBinding.inflate(inflater, parent, false);
        return new FieldViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull FieldViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FieldViewHolder extends RecyclerView.ViewHolder {
        private final ItemFieldCardBinding binding;

        FieldViewHolder(ItemFieldCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(FieldCardItem item) {
            binding.textFieldName.setText(item.getName());
            binding.textFieldCrop.setText(item.getCrop());
            binding.textFieldStatus.setText(item.getStatus());
            binding.textFieldMoisture.setText(item.getMoisture());
            binding.textFieldRisk.setText(item.getRisk());
        }
    }
}
