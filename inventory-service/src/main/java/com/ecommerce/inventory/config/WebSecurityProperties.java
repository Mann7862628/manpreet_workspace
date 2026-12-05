package com.ecommerce.inventory.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Paths that can be called without a JWT. Health and info endpoints are always public. */
@ConfigurationProperties("app.security")
public record WebSecurityProperties(List<String> publicPaths) {

    private static final List<String> ALWAYS_PUBLIC = List.of("/actuator/health", "/actuator/info");

    public WebSecurityProperties {
        List<String> paths = new ArrayList<>(ALWAYS_PUBLIC);
        if (publicPaths != null) {
            paths.addAll(publicPaths);
        }
        publicPaths = List.copyOf(paths);
    }
}
