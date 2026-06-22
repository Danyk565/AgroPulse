package com.example.agropulse.feature.reports;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.ReportContentDto;
import com.example.agropulse.data.api.dto.ReportResponseDto;
import com.example.agropulse.databinding.ActivityReportsBinding;
import com.example.agropulse.util.Labels;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Список сформированных отчётов по доступным полям (spec FR-032). */
public class ReportsActivity extends AppCompatActivity {

    private ActivityReportsBinding binding;
    private ReportsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReportsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        adapter = new ReportsAdapter(this::showReportDetail);
        binding.recyclerReports.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerReports.setAdapter(adapter);

        ApiProvider.ensureSession(this);
        loadReports();
    }

    private void showReportDetail(ReportResponseDto r) {
        ApiProvider.api().getReportContent(r.id).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ReportContentDto> call, @NonNull Response<ReportContentDto> response) {
                ReportContentDto content = response.body();
                if (response.isSuccessful() && content != null && content.sections != null) {
                    renderReportDialog(r, content);
                } else {
                    Toast.makeText(ReportsActivity.this, R.string.reports_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ReportContentDto> call, @NonNull Throwable t) {
                Toast.makeText(ReportsActivity.this, R.string.reports_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Аккуратная структурная форма отчёта: секции с парами «показатель — значение». */
    private void renderReportDialog(ReportResponseDto r, ReportContentDto content) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(8), pad, dp(8));

        if (content.sections != null) {
            boolean first = true;
            for (ReportContentDto.Section section : content.sections) {
                addCollapsibleSection(root, section, first);
                first = false;
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);

        String dialogTitle = content.fieldName + (content.cropName != null ? " · " + content.cropName : "");
        new AlertDialog.Builder(this)
                .setTitle(dialogTitle)
                .setView(scroll)
                .setPositiveButton("Закрыть", null)
                .setNeutralButton(R.string.reports_export_excel, (d, w) -> exportReport(r))
                .show();
    }

    /** Секция-«раскрывашка»: заголовок со стрелкой переключает видимость строк. */
    private void addCollapsibleSection(LinearLayout root, ReportContentDto.Section section, boolean expanded) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(12), 0, dp(6));
        header.setClickable(true);
        header.setFocusable(true);

        TextView title = new TextView(this);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(tp);
        title.setText(section.title);
        title.setTextColor(getColor(R.color.forest_700));
        title.setTextSize(15);
        title.setTypeface(title.getTypeface(), Typeface.BOLD);

        TextView chevron = new TextView(this);
        chevron.setText(expanded ? "▾" : "▸");
        chevron.setTextColor(getColor(R.color.forest_700));
        chevron.setTextSize(16);
        chevron.setTypeface(chevron.getTypeface(), Typeface.BOLD);

        header.addView(title);
        header.addView(chevron);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setVisibility(expanded ? View.VISIBLE : View.GONE);
        if (section.rows != null) {
            for (ReportContentDto.Row row : section.rows) {
                container.addView(buildRow(row.label, row.value));
            }
        }

        header.setOnClickListener(v -> {
            boolean show = container.getVisibility() != View.VISIBLE;
            container.setVisibility(show ? View.VISIBLE : View.GONE);
            chevron.setText(show ? "▾" : "▸");
        });

        root.addView(header);
        root.addView(container);
    }

    private View buildRow(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView l = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l.setLayoutParams(lp);
        l.setText(label);
        l.setTextColor(getColor(R.color.text_muted));
        l.setTextSize(14);

        TextView v = new TextView(this);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vp.leftMargin = dp(12);
        v.setLayoutParams(vp);
        v.setText(value);
        v.setTextColor(getColor(R.color.text_primary));
        v.setTextSize(14);
        v.setTypeface(v.getTypeface(), Typeface.BOLD);
        v.setGravity(Gravity.END);

        row.addView(l);
        row.addView(v);
        return row;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Скачивает Excel-отчёт с бэкенда и открывает/делится им. */
    private void exportReport(ReportResponseDto r) {
        Toast.makeText(this, R.string.reports_export_progress, Toast.LENGTH_SHORT).show();
        ApiProvider.api().exportReport(r.id).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    Toast.makeText(ReportsActivity.this, R.string.reports_export_error, Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    File dir = new File(getCacheDir(), "reports");
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                    File file = new File(dir, "AgroPulse-otchet-" + r.id + ".xlsx");
                    try (OutputStream out = new FileOutputStream(file)) {
                        out.write(body.bytes());
                    }
                    Uri uri = FileProvider.getUriForFile(
                            ReportsActivity.this, getPackageName() + ".fileprovider", file);
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, getString(R.string.reports_export_open)));
                } catch (Exception e) {
                    Toast.makeText(ReportsActivity.this, R.string.reports_export_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Toast.makeText(ReportsActivity.this, R.string.reports_export_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadReports() {
        ApiProvider.api().getReports().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<ReportResponseDto>> call,
                                   @NonNull Response<List<ReportResponseDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    binding.textReportsEmpty.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(ReportsActivity.this, R.string.reports_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ReportResponseDto>> call, @NonNull Throwable t) {
                Toast.makeText(ReportsActivity.this, R.string.reports_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }
}
