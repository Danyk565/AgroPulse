package com.example.agropulse.feature.audit;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.AuditRecordDto;
import com.example.agropulse.databinding.ActivityAuditBinding;
import com.example.agropulse.feature.dashboard.AgronomistWorkspaceActivity;
import com.example.agropulse.feature.profile.ProfileActivity;
import com.example.agropulse.feature.users.UsersActivity;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Журнал аудита (администратор) — реальные данные из {@code /v1/admin/audit}. */
public class AuditActivity extends AppCompatActivity {

    private ActivityAuditBinding binding;
    private final List<AuditRecordDto> raw = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnResetFilters.setOnClickListener(v -> {
            binding.inputFilterType.setText("");
            binding.inputFilterUser.setText("");
        });

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                render();
            }
        };
        binding.inputFilterType.addTextChangedListener(watcher);
        binding.inputFilterUser.addTextChangedListener(watcher);

        setupBottomNav();
        loadAudit();
    }

    private void loadAudit() {
        ApiProvider.ensureSession(this);
        ApiProvider.api().getAudit().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<AuditRecordDto>> call, @NonNull Response<List<AuditRecordDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    raw.clear();
                    raw.addAll(response.body());
                    render();
                } else {
                    Toast.makeText(AuditActivity.this, R.string.audit_load_error, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<AuditRecordDto>> call, @NonNull Throwable t) {
                Toast.makeText(AuditActivity.this, R.string.audit_load_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void render() {
        String typeFilter = text(binding.inputFilterType).toLowerCase();
        String userFilter = text(binding.inputFilterUser).toLowerCase();

        List<AuditItem> items = new ArrayList<>();
        for (AuditRecordDto r : raw) {
            String operation = Labels.actionRu(r.actionType);
            String user = r.userLabel != null ? r.userLabel : "—";
            if (!typeFilter.isEmpty() && !operation.toLowerCase().contains(typeFilter)) {
                continue;
            }
            if (!userFilter.isEmpty() && !user.toLowerCase().contains(userFilter)) {
                continue;
            }
            items.add(new AuditItem(
                    Labels.formatDateTime(r.occurredAt),
                    user,
                    operation,
                    "SUCCESS".equalsIgnoreCase(r.result),
                    "—",
                    r.entityType != null ? r.entityType : "—",
                    Labels.resultRu(r.result)));
        }
        binding.recyclerAudit.setAdapter(new AuditAdapter(items));
    }

    private void setupBottomNav() {
        binding.bottomNav.setSelectedItemId(R.id.nav_audit);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_audit) {
                return true;
            }
            if (id == R.id.nav_users) {
                startActivity(new Intent(this, UsersActivity.class));
                finish();
                return true;
            }
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, AgronomistWorkspaceActivity.class));
                return true;
            }
            return false;
        });
    }

    private String text(android.widget.TextView field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
}
