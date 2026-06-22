package com.example.agropulse.feature.audit;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.databinding.ItemAuditEntryBinding;

import java.util.List;

public class AuditAdapter extends RecyclerView.Adapter<AuditAdapter.VH> {

    private final List<AuditItem> items;

    public AuditAdapter(List<AuditItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAuditEntryBinding b = ItemAuditEntryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ItemAuditEntryBinding b;
        private boolean detailsVisible = false;

        VH(ItemAuditEntryBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(AuditItem item) {
            b.textAuditDateTime.setText(item.dateTime);
            b.textAuditUser.setText(item.user);
            b.textAuditOperation.setText(item.operation);
            b.textAuditIp.setText(item.ip);
            b.textAuditDevice.setText(item.device);
            b.textAuditResult.setText(item.result);

            if (item.success) {
                b.textAuditStatus.setText(R.string.audit_status_success);
                b.textAuditStatus.setBackgroundResource(R.drawable.bg_status_active);
                b.textAuditStatus.setTextColor(b.getRoot().getContext().getColor(R.color.forest_700));
            } else {
                b.textAuditStatus.setText(R.string.audit_status_error);
                b.textAuditStatus.setBackgroundResource(R.drawable.bg_status_blocked);
                b.textAuditStatus.setTextColor(b.getRoot().getContext().getColor(R.color.red_stat));
            }

            detailsVisible = false;
            b.layoutDetails.setVisibility(View.GONE);
            b.textToggleDetails.setText("Показать детали ›");

            b.textToggleDetails.setOnClickListener(v -> {
                detailsVisible = !detailsVisible;
                b.layoutDetails.setVisibility(detailsVisible ? View.VISIBLE : View.GONE);
                b.textToggleDetails.setText(detailsVisible ? "Скрыть детали ‹" : "Показать детали ›");
            });
        }
    }
}
