package com.example.agropulse.feature.observations;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.databinding.ItemObservationBinding;

import java.util.List;

public class ObservationHistoryAdapter extends RecyclerView.Adapter<ObservationHistoryAdapter.ObservationViewHolder> {

    private final List<ObservationListItem> items;

    public ObservationHistoryAdapter(List<ObservationListItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ObservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemObservationBinding binding = ItemObservationBinding.inflate(inflater, parent, false);
        return new ObservationViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ObservationViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ObservationViewHolder extends RecyclerView.ViewHolder {
        private final ItemObservationBinding binding;

        ObservationViewHolder(ItemObservationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ObservationListItem item) {
            binding.textObservationField.setText(item.getField());
            binding.textObservationDate.setText(item.getDate());
            binding.textObservationSummary.setText(item.getSummary());
        }
    }
}
