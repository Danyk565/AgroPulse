package com.example.agropulse.feature.users;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.AdminUserDto;
import com.example.agropulse.data.api.dto.CreateUserRequestDto;
import com.example.agropulse.databinding.ActivityUsersBinding;
import com.example.agropulse.databinding.DialogCreateUserBinding;
import com.example.agropulse.feature.audit.AuditActivity;
import com.example.agropulse.feature.dashboard.AgronomistWorkspaceActivity;
import com.example.agropulse.feature.profile.ProfileActivity;
import com.example.agropulse.util.Labels;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Управление учётными записями (администратор) — реальные вызовы {@code /v1/admin/users}. */
public class UsersActivity extends AppCompatActivity {

    private ActivityUsersBinding binding;
    private UsersAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new UsersAdapter(this::toggleBlock, this::showCreateUserDialog);
        binding.recyclerUsers.setAdapter(adapter);

        setupBottomNav();
        loadUsers();
    }

    private void loadUsers() {
        ApiProvider.ensureSession(this);
        ApiProvider.api().getAdminUsers().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<AdminUserDto>> call, @NonNull Response<List<AdminUserDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                } else {
                    toast(getString(R.string.users_load_error));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<AdminUserDto>> call, @NonNull Throwable t) {
                toast(getString(R.string.users_load_error));
            }
        });
    }

    private void toggleBlock(AdminUserDto user) {
        boolean blocked = "BLOCKED".equalsIgnoreCase(user.status);
        Call<AdminUserDto> call = blocked
                ? ApiProvider.api().unblockUser(user.id)
                : ApiProvider.api().blockUser(user.id);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AdminUserDto> call, @NonNull Response<AdminUserDto> response) {
                if (response.isSuccessful()) {
                    loadUsers();
                } else {
                    toast(getString(R.string.users_action_error));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AdminUserDto> call, @NonNull Throwable t) {
                toast(getString(R.string.users_action_error));
            }
        });
    }

    private void showCreateUserDialog() {
        DialogCreateUserBinding d = DialogCreateUserBinding.inflate(LayoutInflater.from(this));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(d.getRoot()).create();

        String[] roles = {"Агроном", "Администратор"};
        d.dropdownUserRole.setAdapter(new android.widget.ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, roles));

        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                d.btnSaveUser.setEnabled(
                        !text(d.inputUserLogin).isEmpty()
                                && !text(d.inputUserName).isEmpty()
                                && !text(d.dropdownUserRole).isEmpty()
                                && text(d.inputUserPassword).length() >= 8);
            }
        };
        d.inputUserLogin.addTextChangedListener(watcher);
        d.inputUserName.addTextChangedListener(watcher);
        d.dropdownUserRole.addTextChangedListener(watcher);
        d.inputUserPassword.addTextChangedListener(watcher);

        d.btnCancelCreateUser.setOnClickListener(v -> dialog.dismiss());
        d.btnSaveUser.setOnClickListener(v -> {
            CreateUserRequestDto req = new CreateUserRequestDto(
                    text(d.inputUserLogin), text(d.inputUserName),
                    text(d.inputUserEmail).isEmpty() ? null : text(d.inputUserEmail),
                    Labels.roleCode(text(d.dropdownUserRole)), text(d.inputUserPassword));
            d.btnSaveUser.setEnabled(false);
            ApiProvider.api().createUser(req).enqueue(new Callback<>() {
                @Override
                public void onResponse(@NonNull Call<AdminUserDto> call, @NonNull Response<AdminUserDto> response) {
                    if (response.isSuccessful()) {
                        dialog.dismiss();
                        loadUsers();
                    } else if (response.code() == 409) {
                        toast(getString(R.string.users_create_duplicate));
                        d.btnSaveUser.setEnabled(true);
                    } else {
                        toast(getString(R.string.users_create_error));
                        d.btnSaveUser.setEnabled(true);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<AdminUserDto> call, @NonNull Throwable t) {
                    toast(getString(R.string.users_create_error));
                    d.btnSaveUser.setEnabled(true);
                }
            });
        });

        dialog.show();
    }

    private void setupBottomNav() {
        binding.bottomNav.setSelectedItemId(R.id.nav_users);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_users) {
                return true;
            }
            if (id == R.id.nav_audit) {
                startActivity(new Intent(this, AuditActivity.class));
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
