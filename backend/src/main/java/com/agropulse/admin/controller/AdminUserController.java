package com.agropulse.admin.controller;

import com.agropulse.admin.AdminAccess;
import com.agropulse.admin.dto.AdminUserDto;
import com.agropulse.admin.dto.CreateUserRequest;
import com.agropulse.admin.dto.ResetPasswordRequest;
import com.agropulse.admin.dto.UpdateUserRequest;
import com.agropulse.admin.service.AdminUserService;
import com.agropulse.auth.model.User;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Управление учётными записями (только администратор). */
@RestController
@RequestMapping("/v1/admin/users")
public class AdminUserController {

    private final AdminUserService service;
    private final AdminAccess adminAccess;

    public AdminUserController(AdminUserService service, AdminAccess adminAccess) {
        this.service = service;
        this.adminAccess = adminAccess;
    }

    @GetMapping
    public ResponseEntity<List<AdminUserDto>> list(Authentication auth) {
        adminAccess.requireAdmin(auth);
        return ResponseEntity.ok(service.list());
    }

    @PostMapping
    public ResponseEntity<AdminUserDto> create(@Valid @RequestBody CreateUserRequest req, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req, admin.getId()));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AdminUserDto> update(
            @PathVariable UUID id, @RequestBody UpdateUserRequest req, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        return ResponseEntity.ok(service.update(id, req, admin.getId()));
    }

    @PostMapping("/{id}/block")
    public ResponseEntity<AdminUserDto> block(@PathVariable UUID id, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        return ResponseEntity.ok(service.block(id, admin.getId()));
    }

    @PostMapping("/{id}/unblock")
    public ResponseEntity<AdminUserDto> unblock(@PathVariable UUID id, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        return ResponseEntity.ok(service.unblock(id, admin.getId()));
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable UUID id, @Valid @RequestBody ResetPasswordRequest req, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        service.resetPassword(id, req.password(), admin.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Authentication auth) {
        User admin = adminAccess.requireAdmin(auth);
        service.delete(id, admin.getId());
        return ResponseEntity.noContent().build();
    }
}
