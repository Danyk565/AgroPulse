package com.example.agropulse.data.api.dto;

public class CreateUserRequestDto {
    public String login;
    public String fullName;
    public String email;
    public String role;
    public String password;

    public CreateUserRequestDto(String login, String fullName, String email, String role, String password) {
        this.login = login;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.password = password;
    }
}
