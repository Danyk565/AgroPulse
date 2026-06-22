package com.example.agropulse.data.api.dto;

public class LoginRequestDto {
    public String login;
    public String password;

    public LoginRequestDto(String login, String password) {
        this.login = login;
        this.password = password;
    }
}
