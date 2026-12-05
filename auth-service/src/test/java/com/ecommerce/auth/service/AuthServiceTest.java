package com.ecommerce.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecommerce.auth.client.AuditClient;
import com.ecommerce.auth.config.LoginProperties;
import com.ecommerce.auth.dto.LoginRequest;
import com.ecommerce.auth.dto.RegisterRequest;
import com.ecommerce.auth.dto.TokenResponse;
import com.ecommerce.auth.entity.LoginAttempt;
import com.ecommerce.auth.entity.RefreshToken;
import com.ecommerce.auth.entity.Role;
import com.ecommerce.auth.entity.User;
import com.ecommerce.auth.exception.AuthException;
import com.ecommerce.auth.exception.ConflictException;
import com.ecommerce.auth.repository.LoginAttemptRepository;
import com.ecommerce.auth.repository.RefreshTokenRepository;
import com.ecommerce.auth.repository.RoleRepository;
import com.ecommerce.auth.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private LoginAttemptRepository loginAttemptRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TokenService tokenService;
    @Mock private AuditClient auditClient;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, refreshTokenRepository, loginAttemptRepository,
                passwordEncoder, tokenService, auditClient, new LoginProperties(5, Duration.ofMinutes(15)),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldRegisterNewUserAsCustomerWithHashedPassword() {
        when(userRepository.existsByEmailIgnoreCase("ann@example.com")).thenReturn(false);
        when(roleRepository.findByName(Role.CUSTOMER)).thenReturn(Optional.of(new Role(Role.CUSTOMER)));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = authService.register(new RegisterRequest(" Ann@Example.com ", "secret123", "Ann"));

        assertThat(response.email()).isEqualTo("ann@example.com");
        assertThat(response.roles()).containsExactly(Role.CUSTOMER);
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void shouldRejectRegistrationWhenEmailAlreadyExists() {
        when(userRepository.existsByEmailIgnoreCase("ann@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("ann@example.com", "secret123", "Ann")))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldIssueTokensAndRecordSuccessOnValidLogin() {
        User user = activeUser();
        when(loginAttemptRepository.countByEmailIgnoreCaseAndSuccessFalseAndAttemptedAtAfter(eq("ann@example.com"), any()))
                .thenReturn(0L);
        when(userRepository.findByEmailIgnoreCase("ann@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(tokenService.newRefreshToken()).thenReturn("refresh");
        when(tokenService.issueAccessToken(user)).thenReturn("access");
        when(tokenService.accessTokenTtlSeconds()).thenReturn(900L);

        TokenResponse tokens = authService.login(new LoginRequest("ann@example.com", "secret123"), "1.2.3.4", "test");

        assertThat(tokens.accessToken()).isEqualTo("access");
        assertThat(tokens.refreshToken()).isEqualTo("refresh");
        assertThat(tokens.tokenType()).isEqualTo("Bearer");
        ArgumentCaptor<LoginAttempt> attempt = ArgumentCaptor.forClass(LoginAttempt.class);
        verify(loginAttemptRepository).save(attempt.capture());
        assertThat(attempt.getValue().isSuccess()).isTrue();
        ArgumentCaptor<RefreshToken> stored = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(stored.capture());
        assertThat(stored.getValue().getTokenHash()).isEqualTo(TokenService.sha256("refresh"));
    }

    @Test
    void shouldRecordFailedAttemptOnWrongPassword() {
        when(userRepository.findByEmailIgnoreCase("ann@example.com")).thenReturn(Optional.of(activeUser()));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ann@example.com", "wrong"), "1.2.3.4", "test"))
                .isInstanceOf(AuthException.class)
                .extracting("status").isEqualTo(HttpStatus.UNAUTHORIZED);
        ArgumentCaptor<LoginAttempt> attempt = ArgumentCaptor.forClass(LoginAttempt.class);
        verify(loginAttemptRepository).save(attempt.capture());
        assertThat(attempt.getValue().isSuccess()).isFalse();
    }

    @Test
    void shouldLockAccountAfterTooManyFailedLogins() {
        when(loginAttemptRepository.countByEmailIgnoreCaseAndSuccessFalseAndAttemptedAtAfter(
                "ann@example.com", NOW.minus(Duration.ofMinutes(15)))).thenReturn(5L);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ann@example.com", "secret123"), "1.2.3.4", "test"))
                .isInstanceOf(AuthException.class)
                .extracting("status").isEqualTo(HttpStatus.LOCKED);
        verify(userRepository, never()).findByEmailIgnoreCase(anyString());
    }

    @Test
    void shouldRotateRefreshToken() {
        User user = activeUser();
        RefreshToken existing = new RefreshToken(user, TokenService.sha256("old"), NOW.plusSeconds(60));
        when(refreshTokenRepository.findByTokenHash(TokenService.sha256("old"))).thenReturn(Optional.of(existing));
        when(tokenService.newRefreshToken()).thenReturn("new");
        when(tokenService.issueAccessToken(user)).thenReturn("access");

        TokenResponse tokens = authService.refresh("old");

        assertThat(existing.isRevoked()).isTrue();
        assertThat(tokens.refreshToken()).isEqualTo("new");
    }

    @Test
    void shouldRejectExpiredRefreshToken() {
        RefreshToken expired = new RefreshToken(activeUser(), TokenService.sha256("old"), NOW.minusSeconds(1));
        when(refreshTokenRepository.findByTokenHash(TokenService.sha256("old"))).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.refresh("old")).isInstanceOf(AuthException.class);
    }

    private static User activeUser() {
        User user = new User("ann@example.com", "hashed", "Ann");
        user.addRole(new Role(Role.CUSTOMER));
        return user;
    }
}
