package com.example.agropulse.feature.forecasts;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.databinding.ItemForecastBinding;

import java.util.List;

public class ForecastHistoryAdapter extends RecyclerView.Adapter<ForecastHistoryAdapter.ForecastViewHolder> {

    private final List<ForecastListItem> items;

    public ForecastHistoryAdapter(List<ForecastListItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ForecastViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemForecastBinding binding = ItemForecastBinding.inflate(inflater, parent, false);
        return new ForecastViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ForecastViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ForecastViewHolder extends RecyclerView.ViewHolder {
        private final ItemForecastBinding binding;

        ForecastViewHolder(ItemForecastBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ForecastListItem item) {
            binding.textForecastField.setText(item.getField());
            binding.textForecastCrop.setText(item.getCrop());
            binding.textForecastDateYield.setText(
                    binding.getRoot().getContext().getString(
                            R.string.forecast_date_yield,
                            item.getDate(),
                            item.getYield()
                    )
            );
            binding.textForecastStatus.setText(item.getStatus());
        }
    }
}
