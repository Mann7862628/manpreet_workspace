package com.ecommerce.auth.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Account lockout: {@code maxFailedAttempts} failures within {@code lockoutWindow} blocks login. */
@ConfigurationProperties("app.login")
public record LoginProperties(int maxFailedAttempts, Duration lockoutWindow) {

    public LoginProperties {
        maxFailedAttempts = maxFailedAttempts <= 0 ? 5 : maxFailedAttempts;
        lockoutWindow = lockoutWindow == null ? Duration.ofMinutes(15) : lockoutWindow;
    }
}
