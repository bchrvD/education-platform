package ru.dbocharov.assessment.client.identityClient;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "clients.identity")
public record IdentityClientProperties(
        String url,
        Duration connectTimeout,
        Duration readTimeout,
        String clientId,
        String clientSecret
) {}
