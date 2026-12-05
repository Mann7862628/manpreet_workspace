package com.ecommerce.auth.service;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.auth.client.AuditClient;
import com.ecommerce.auth.config.LoginProperties;
import com.ecommerce.auth.dto.LoginRequest;
import com.ecommerce.auth.dto.RegisterRequest;
import com.ecommerce.auth.dto.TokenResponse;
import com.ecommerce.auth.dto.UserResponse;
import com.ecommerce.auth.entity.LoginAttempt;
import com.ecommerce.auth.entity.RefreshToken;
import com.ecommerce.auth.entity.Role;
import com.ecommerce.auth.entity.User;
import com.ecommerce.auth.exception.AuthException;
import com.ecommerce.auth.exception.ConflictException;
import com.ecommerce.auth.mapper.UserMapper;
import com.ecommerce.auth.repository.LoginAttemptRepository;
import com.ecommerce.auth.repository.RefreshTokenRepository;
import com.ecommerce.auth.repository.RoleRepository;
import com.ecommerce.auth.repository.UserRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuditClient auditClient;
    private final LoginProperties loginProperties;
    private final Clock clock;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository, LoginAttemptRepository loginAttemptRepository,
            PasswordEncoder passwordEncoder, TokenService tokenService, AuditClient auditClient,
            LoginProperties loginProperties, Clock clock) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.loginAttemptRepository = loginAttemptRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.auditClient = auditClient;
        this.loginProperties = loginProperties;
        this.clock = clock;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalise(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered");
        }
        Role customer = roleRepository.findByName(Role.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("Role CUSTOMER missing - check migrations"));
        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        user.addRole(customer);
        User saved = userRepository.save(user);
        log.info("User {} registered", saved.getId());
        auditClient.securityEvent(String.valueOf(saved.getId()), "REGISTERED", null, null);
        return UserMapper.toResponse(saved);
    }

    /** Failed attempts are kept even though an exception is thrown, so the lockout counter works. */
    @Transactional(noRollbackFor = AuthException.class)
    public TokenResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String email = normalise(request.email());
        Instant now = clock.instant();

        long recentFailures = loginAttemptRepository.countByEmailIgnoreCaseAndSuccessFalseAndAttemptedAtAfter(
                email, now.minus(loginProperties.lockoutWindow()));
        if (recentFailures >= loginProperties.maxFailedAttempts()) {
            throw AuthException.accountLocked();
        }

        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginAttemptRepository.save(new LoginAttempt(email, ipAddress, false, now));
            if (user != null) {
                auditClient.securityEvent(String.valueOf(user.getId()), "LOGIN_FAILED", ipAddress, userAgent);
            }
            throw AuthException.invalidCredentials();
        }
        if (!user.isActive()) {
            throw AuthException.accountDisabled();
        }

        loginAttemptRepository.save(new LoginAttempt(email, ipAddress, true, now));
        auditClient.securityEvent(String.valueOf(user.getId()), "LOGIN_SUCCESS", ipAddress, userAgent);
        return issueTokens(user);
    }

    /** Rotates the refresh token: the old one is revoked and a new pair is returned. */
    @Transactional
    public TokenResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(TokenService.sha256(refreshToken))
                .orElseThrow(AuthException::invalidRefreshToken);
        if (!stored.isUsable(clock.instant())) {
            throw AuthException.invalidRefreshToken();
        }
        stored.revoke();
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByTokenHash(TokenService.sha256(refreshToken)).ifPresent(token -> {
            token.revoke();
            auditClient.securityEvent(String.valueOf(token.getUser().getId()), "LOGOUT", null, null);
        });
    }

    private TokenResponse issueTokens(User user) {
        String refreshToken = tokenService.newRefreshToken();
        refreshTokenRepository.save(
                new RefreshToken(user, TokenService.sha256(refreshToken), tokenService.refreshTokenExpiry()));
        return TokenResponse.bearer(tokenService.issueAccessToken(user), refreshToken, tokenService.accessTokenTtlSeconds());
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase();
    }
}
