package com.ecommerce.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.auth.config.AppConfig;
import com.ecommerce.auth.config.SecurityConfig;
import com.ecommerce.auth.dto.UserResponse;
import com.ecommerce.auth.exception.AuthException;
import com.ecommerce.auth.service.AuthService;
import com.ecommerce.auth.service.UserService;

@WebMvcTest({AuthController.class, UserController.class})
@Import({SecurityConfig.class, AppConfig.class})
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private AuthService authService;
    @MockitoBean private UserService userService;

    private static final UserResponse ANN =
            new UserResponse(1L, "ann@example.com", "Ann", "ACTIVE", Set.of("CUSTOMER"), Instant.parse("2026-01-01T00:00:00Z"));

    @Test
    void shouldReturn201WithLocationOnRegister() throws Exception {
        when(authService.register(any())).thenReturn(ANN);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ann@example.com","password":"secret123","fullName":"Ann"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/users/1"))
                .andExpect(jsonPath("$.email").value("ann@example.com"));
    }

    @Test
    void shouldReturn400ProblemDetailWhenRegisterRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"short","fullName":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldReturn423WhenAccountIsLocked() throws Exception {
        when(authService.login(any(), any(), any())).thenThrow(AuthException.accountLocked());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ann@example.com","password":"secret123"}
                                """))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.title").value("Locked"));
    }

    @Test
    void shouldReturn401ForMeWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnCurrentUserFromTokenSubject() throws Exception {
        when(userService.getUser(1L)).thenReturn(ANN);

        mockMvc.perform(get("/api/v1/users/me").with(jwt().jwt(j -> j.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldForbidCustomerFromReadingOtherUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users/2")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
    }
}
