package com.example.agropulse.data;

import android.content.Context;

import com.example.agropulse.data.api.AgroPulseApi;
import com.example.agropulse.data.auth.SecureTokenStore;
import com.example.agropulse.data.auth.SessionManager;

import retrofit2.Retrofit;

/**
 * Единая точка доступа к сети: один общий {@link SessionManager} (хранит JWT) и один
 * Retrofit-клиент. Базовый URL указывает на хост разработки через адрес эмулятора Android.
 */
public final class ApiProvider {

    /**
     * Для реального телефона по USB используем 127.0.0.1 + `adb reverse tcp:8081 tcp:8081`
     * (порт телефона пробрасывается на бэкенд ПК). Для эмулятора было 10.0.2.2:8081.
     */
    public static final String BASE_URL = "http://127.0.0.1:8081/";

    private static final SessionManager SESSION = new SessionManager();
    private static AgroPulseApi api;

    private ApiProvider() {
    }

    public static SessionManager session() {
        return SESSION;
    }

    public static synchronized AgroPulseApi api() {
        if (api == null) {
            Retrofit retrofit = ApiClientFactory.create(BASE_URL, SESSION);
            api = retrofit.create(AgroPulseApi.class);
        }
        return api;
    }

    /** Подхватывает сохранённый токен в общую сессию, если она ещё пуста (например, после перезапуска). */
    public static void ensureSession(Context context) {
        if (SESSION.getSessionState().getAccessToken() != null) {
            return;
        }
        try {
            String token = new SecureTokenStore(context).getAccessToken();
            if (token != null && !token.isBlank()) {
                SESSION.updateSession(token, null);
            }
        } catch (Exception ignored) {
            // нет сохранённого токена — останется неавторизованным
        }
    }
}
