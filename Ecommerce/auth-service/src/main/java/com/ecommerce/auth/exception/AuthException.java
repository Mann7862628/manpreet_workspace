package com.ecommerce.auth.exception;

import org.springframework.http.HttpStatus;

/** Authentication failures. Messages are generic so they don't reveal which accounts exist. */
public class AuthException extends ApiException {

    private AuthException(HttpStatus status, String title, String detail) {
        super(status, title, detail);
    }

    public static AuthException invalidCredentials() {
        return new AuthException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Invalid email or password");
    }

    public static AuthException accountLocked() {
        return new AuthException(HttpStatus.LOCKED, "Locked", "Too many failed logins. Try again later");
    }

    public static AuthException accountDisabled() {
        return new AuthException(HttpStatus.FORBIDDEN, "Forbidden", "Account is not active");
    }

    public static AuthException invalidRefreshToken() {
        return new AuthException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Refresh token is invalid or expired");
    }
}
