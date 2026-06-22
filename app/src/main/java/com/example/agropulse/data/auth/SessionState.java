package com.example.agropulse.data.auth;

public class SessionState {
    private String accessToken;
    private String refreshToken;
    private boolean authenticated;

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
        this.authenticated = accessToken != null && !accessToken.isBlank();
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void clear() {
        this.accessToken = null;
        this.refreshToken = null;
        this.authenticated = false;
    }
}
