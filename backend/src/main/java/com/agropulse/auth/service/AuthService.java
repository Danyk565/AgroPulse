package com.agropulse.auth.service;

import com.agropulse.audit.AuditService;
import com.agropulse.auth.JwtTokenService;
import com.agropulse.auth.dto.AuthResponse;
import com.agropulse.auth.dto.LoginRequest;
import com.agropulse.auth.dto.UserProfileDto;
import com.agropulse.auth.exception.AccountLockedException;
import com.agropulse.auth.exception.InvalidCredentialsException;
import com.agropulse.auth.model.User;
import com.agropulse.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository,
                       JwtTokenService jwtTokenService,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // Разрешаем вход по логину ИЛИ по email (поле на экране подписано «email»).
        String identifier = request.login() == null ? "" : request.login().trim();
        User user = userRepository.findByLogin(identifier)
                .or(() -> userRepository.findByEmail(identifier.toLowerCase()))
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getStatus() != User.Status.ACTIVE) {
            throw new InvalidCredentialsException();
        }

        if (user.isLocked()) {
            throw new AccountLockedException();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.incrementFailedAttempts();
            if (user.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
                user.lock(LOCK_DURATION);
            }
            userRepository.save(user);
            throw new InvalidCredentialsException();
        }

        // Successful login
        user.resetFailedAttempts();
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        auditService.record(user.getId(), "LOGIN", "USER", user.getId(), AuditService.RESULT_SUCCESS);

        String accessToken = jwtTokenService.issueAccessToken(user.getId().toString());
        String refreshToken = jwtTokenService.issueRefreshToken(user.getId().toString());

        UserProfileDto profile = toProfileDto(user);

        return new AuthResponse(accessToken, refreshToken, profile);
    }

    public UserProfileDto toProfileDto(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );
    }
}
