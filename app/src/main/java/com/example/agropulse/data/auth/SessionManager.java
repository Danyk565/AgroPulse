package com.example.agropulse.data.auth;

public class SessionManager {
    private final SessionState sessionState = new SessionState();

    public SessionState getSessionState() {
        return sessionState;
    }

    public void updateSession(String accessToken, String refreshToken) {
        sessionState.setAccessToken(accessToken);
        sessionState.setRefreshToken(refreshToken);
    }

    public void clearSession() {
        sessionState.clear();
    }
}
