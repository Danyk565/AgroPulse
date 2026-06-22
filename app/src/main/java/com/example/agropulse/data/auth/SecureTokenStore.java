package com.example.agropulse.data.auth;

import android.content.Context;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class SecureTokenStore {
    private static final String FILE_NAME = "agropulse_secure_tokens";
    private static final String ACCESS_TOKEN_KEY = "access_token";
    private static final String REFRESH_TOKEN_KEY = "refresh_token";

    private final Context context;

    public SecureTokenStore(Context context) {
        this.context = context.getApplicationContext();
    }

    public void saveTokens(String accessToken, String refreshToken) throws Exception {
        var prefs = buildPreferences();
        prefs.edit()
                .putString(ACCESS_TOKEN_KEY, accessToken)
                .putString(REFRESH_TOKEN_KEY, refreshToken)
                .apply();
    }

    public String getAccessToken() throws Exception {
        return buildPreferences().getString(ACCESS_TOKEN_KEY, null);
    }

    public void clear() throws Exception {
        buildPreferences().edit().clear().apply();
    }

    private android.content.SharedPreferences buildPreferences() throws Exception {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();

        return EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }
}
