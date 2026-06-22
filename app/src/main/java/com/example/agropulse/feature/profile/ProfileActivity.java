package com.example.agropulse.feature.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.databinding.ActivityProfileBinding;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        com.example.agropulse.util.BottomNavHelper.setup(
                this, binding.bottomNav, com.example.agropulse.R.id.nav_profile);
        binding.buttonChangePassword.setEnabled(false);

        bindProfile();

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateChangeButtonState();
            }
        };

        binding.inputOldPassword.addTextChangedListener(watcher);
        binding.inputNewPassword.addTextChangedListener(watcher);
        binding.inputConfirmPassword.addTextChangedListener(watcher);

        binding.buttonChangePassword.setOnClickListener(v -> {
            binding.layoutSuccess.setVisibility(View.VISIBLE);
            binding.inputOldPassword.setText("");
            binding.inputNewPassword.setText("");
            binding.inputConfirmPassword.setText("");
        });
    }

    /** Заполняет шапку профиля данными вошедшего пользователя (сохранены при логине). */
    private void bindProfile() {
        var prefs = getSharedPreferences("agropulse_session", MODE_PRIVATE);
        String name = prefs.getString("display_name", null);
        String email = prefs.getString("email", null);
        String role = prefs.getString("role", null);

        if (name != null && !name.isBlank()) {
            binding.textProfileName.setText(name);
            binding.textProfileAvatar.setText(initials(name));
            binding.inputProfileNameField.setText(name);
        }
        if (email != null && !email.isBlank()) {
            binding.textProfileEmail.setText(email);
            binding.inputProfileEmail.setText(email);
        } else {
            binding.textProfileEmail.setText("—");
            binding.inputProfileEmail.setText("—");
        }
        int roleRes = "ADMIN".equalsIgnoreCase(role)
                ? com.example.agropulse.R.string.profile_role_admin
                : com.example.agropulse.R.string.profile_role_agronomist;
        binding.textProfileRole.setText(roleRes);
        binding.inputProfileRoleField.setText(roleRes);
    }

    private String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        }
        return name.substring(0, Math.min(2, name.length())).toUpperCase();
    }

    private void updateChangeButtonState() {
        String oldPwd = getText(binding.inputOldPassword);
        String newPwd = getText(binding.inputNewPassword);
        String confirmPwd = getText(binding.inputConfirmPassword);
        binding.buttonChangePassword.setEnabled(
                !oldPwd.isEmpty() && !newPwd.isEmpty() && newPwd.equals(confirmPwd)
        );
    }

    private String getText(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
