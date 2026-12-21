package ru.dbocharov.identity.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

@ConfigurationProperties(prefix = "security.service-auth")
public record ServiceAuthProperties(
        Duration tokenTtl,
        Map<String, ClientRegistration> clients
) {
    public record  ClientRegistration(
            String secretHash,
            String audience,
            String scope
    )
    {}
}

