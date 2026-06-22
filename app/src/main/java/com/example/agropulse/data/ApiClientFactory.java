package com.example.agropulse.data;

import com.example.agropulse.data.auth.SessionManager;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClientFactory {
    private ApiClientFactory() {
    }

    public static Retrofit create(String baseUrl, SessionManager sessionManager) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            String token = sessionManager.getSessionState().getAccessToken();

            if (token == null || token.isBlank()) {
                return chain.proceed(original);
            }

            Request authenticated = original.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .build();

            return chain.proceed(authenticated);
        };

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .build();

        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}
