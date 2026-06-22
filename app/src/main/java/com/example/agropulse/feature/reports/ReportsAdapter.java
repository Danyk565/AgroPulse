package com.example.agropulse.feature.reports;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.data.api.dto.ReportResponseDto;
import com.example.agropulse.databinding.ItemReportBinding;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

public class ReportsAdapter extends RecyclerView.Adapter<ReportsAdapter.VH> {

    public interface OnReportClick {
        void onClick(ReportResponseDto report);
    }

    private final List<ReportResponseDto> items = new ArrayList<>();
    private final OnReportClick listener;

    public ReportsAdapter(OnReportClick listener) {
        this.listener = listener;
    }

    public void setItems(List<ReportResponseDto> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ItemReportBinding b;

        VH(ItemReportBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(ReportResponseDto r, OnReportClick listener) {
            b.getRoot().setOnClickListener(v -> listener.onClick(r));
            String title = r.fieldName;
            if (r.cropName != null) {
                title = title + " • " + r.cropName;
            }
            b.textReportTitle.setText(title);
            b.textReportDate.setText(Labels.formatDateTime(r.generatedAt));
            b.textReportSummary.setText(r.summary);

            b.textReportRisk.setText(Labels.riskRu(r.riskLevel));
            boolean high = "HIGH".equalsIgnoreCase(r.riskLevel);
            b.textReportRisk.setBackgroundResource(high ? R.drawable.bg_status_blocked : R.drawable.bg_status_active);
            b.textReportRisk.setTextColor(b.getRoot().getContext().getColor(high ? R.color.red_stat : R.color.forest_700));
        }
    }
}
