package com.example.agropulse.feature.users;

public class UserItem {
    public final String name;
    public final String email;
    public final String role;
    public boolean blocked;

    public UserItem(String name, String email, String role, boolean blocked) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.blocked = blocked;
    }

    public String initials() {
        String[] parts = name.split(" ");
        if (parts.length >= 2) return parts[0].substring(0, 1) + parts[1].substring(0, 1);
        return name.substring(0, Math.min(2, name.length())).toUpperCase();
    }
}
