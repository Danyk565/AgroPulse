package com.example.agropulse.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.agropulse.R;
import com.example.agropulse.data.ApiProvider;
import com.example.agropulse.data.api.dto.AuthResponseDto;
import com.example.agropulse.data.api.dto.LoginRequestDto;
import com.example.agropulse.data.auth.SecureTokenStore;
import com.example.agropulse.databinding.ActivityLoginBinding;
import com.example.agropulse.feature.dashboard.AgronomistWorkspaceActivity;
import com.example.agropulse.feature.users.UsersActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Экран входа. Выполняет реальный {@code POST /v1/auth/login}, сохраняет JWT в общую
 * сессию и в защищённое хранилище, после чего открывает рабочий кабинет агронома.
 *
 * <p>Демо-учётка (seed): логин {@code ivanov}, пароль {@code AgroPulse2026}.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.buttonLogin.setEnabled(false);

        TextWatcher fieldWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateLoginButtonState();
            }
        };

        binding.inputEmail.addTextChangedListener(fieldWatcher);
        binding.inputPassword.addTextChangedListener(fieldWatcher);

        binding.buttonLogin.setOnClickListener(view -> attemptLogin());
    }

    private void updateLoginButtonState() {
        String login = getText(binding.inputEmail);
        String password = getText(binding.inputPassword);
        binding.buttonLogin.setEnabled(!login.isEmpty() && !password.isEmpty());
    }

    private void attemptLogin() {
        String login = getText(binding.inputEmail);
        String password = getText(binding.inputPassword);

        binding.layoutError.setVisibility(View.GONE);
        binding.buttonLogin.setEnabled(false);

        ApiProvider.api().login(new LoginRequestDto(login, password)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponseDto> call, @NonNull Response<AuthResponseDto> response) {
                AuthResponseDto body = response.body();
                if (response.isSuccessful() && body != null && body.accessToken != null) {
                    onLoginSuccess(body, login);
                } else {
                    showError(R.string.login_error_invalid);
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponseDto> call, @NonNull Throwable t) {
                showError(R.string.login_error_network);
            }
        });
    }

    private void onLoginSuccess(AuthResponseDto body, String login) {
        ApiProvider.session().updateSession(body.accessToken, body.refreshToken);
        try {
            new SecureTokenStore(this).saveTokens(body.accessToken, body.refreshToken);
        } catch (Exception ignored) {
            // не критично: сессия уже в памяти для текущего запуска
        }

        String displayName = body.user != null && body.user.fullName != null ? body.user.fullName : login;
        String role = body.user != null ? body.user.role : null;
        String email = body.user != null ? body.user.email : null;
        getSharedPreferences("agropulse_session", MODE_PRIVATE)
                .edit()
                .putString("display_name", displayName)
                .putString("email", email)
                .putString("role", role)
                .apply();

        Intent intent;
        if ("ADMIN".equalsIgnoreCase(role)) {
            intent = new Intent(this, UsersActivity.class);
        } else {
            intent = new Intent(this, AgronomistWorkspaceActivity.class);
            intent.putExtra(AgronomistWorkspaceActivity.EXTRA_LOGIN, displayName);
        }
        startActivity(intent);
        finish();
    }

    private void showError(int messageRes) {
        binding.textError.setText(messageRes);
        binding.layoutError.setVisibility(View.VISIBLE);
        binding.buttonLogin.setEnabled(true);
    }

    private String getText(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
}
