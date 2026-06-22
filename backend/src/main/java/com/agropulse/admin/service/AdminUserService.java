package com.agropulse.admin.service;

import com.agropulse.admin.dto.AdminUserDto;
import com.agropulse.admin.dto.CreateUserRequest;
import com.agropulse.admin.dto.UpdateUserRequest;
import com.agropulse.audit.AuditService;
import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Управление учётными записями для администратора (spec FR-034). */
@Service
public class AdminUserService {

    private static final String ENTITY_USER = "USER";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminUserService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> list() {
        return userRepository.findAll().stream()
                .filter(u -> u.getStatus() != User.Status.DELETED)
                .map(AdminUserService::toDto)
                .toList();
    }

    @Transactional
    public AdminUserDto create(CreateUserRequest req, UUID actorId) {
        if (userRepository.existsByLogin(req.login())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Пользователь с таким логином уже существует");
        }
        if (req.email() != null && !req.email().isBlank() && userRepository.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Пользователь с таким email уже существует");
        }

        User user = new User();
        user.setLogin(req.login());
        user.setFullName(req.fullName());
        user.setEmail(req.email() == null || req.email().isBlank() ? null : req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(parseRole(req.role()));
        user.setStatus(User.Status.ACTIVE);
        User saved = userRepository.save(user);

        auditService.record(actorId, "CREATE_USER", ENTITY_USER, saved.getId(), AuditService.RESULT_SUCCESS);
        return toDto(saved);
    }

    @Transactional
    public AdminUserDto update(UUID id, UpdateUserRequest req, UUID actorId) {
        User user = require(id);
        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName());
        }
        if (req.email() != null) {
            user.setEmail(req.email().isBlank() ? null : req.email());
        }
        if (req.role() != null && !req.role().isBlank()) {
            user.setRole(parseRole(req.role()));
        }
        User saved = userRepository.save(user);
        auditService.record(actorId, "UPDATE_USER", ENTITY_USER, id, AuditService.RESULT_SUCCESS);
        return toDto(saved);
    }

    @Transactional
    public AdminUserDto block(UUID id, UUID actorId) {
        User user = require(id);
        user.setStatus(User.Status.BLOCKED);
        User saved = userRepository.save(user);
        auditService.record(actorId, "BLOCK_USER", ENTITY_USER, id, AuditService.RESULT_SUCCESS);
        return toDto(saved);
    }

    @Transactional
    public AdminUserDto unblock(UUID id, UUID actorId) {
        User user = require(id);
        user.setStatus(User.Status.ACTIVE);
        user.resetFailedAttempts();
        User saved = userRepository.save(user);
        auditService.record(actorId, "UNBLOCK_USER", ENTITY_USER, id, AuditService.RESULT_SUCCESS);
        return toDto(saved);
    }

    @Transactional
    public void resetPassword(UUID id, String newPassword, UUID actorId) {
        User user = require(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.resetFailedAttempts();
        userRepository.save(user);
        auditService.record(actorId, "RESET_PASSWORD", ENTITY_USER, id, AuditService.RESULT_SUCCESS);
    }

    @Transactional
    public void delete(UUID id, UUID actorId) {
        User user = require(id);
        user.setStatus(User.Status.DELETED);
        userRepository.save(user);
        auditService.record(actorId, "DELETE_USER", ENTITY_USER, id, AuditService.RESULT_SUCCESS);
    }

    private User require(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }

    private User.Role parseRole(String role) {
        try {
            return User.Role.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Недопустимая роль: " + role);
        }
    }

    private static AdminUserDto toDto(User u) {
        return new AdminUserDto(
                u.getId(), u.getLogin(), u.getFullName(), u.getEmail(),
                u.getRole().name(), u.getStatus().name(), u.getLastLoginAt());
    }
}
