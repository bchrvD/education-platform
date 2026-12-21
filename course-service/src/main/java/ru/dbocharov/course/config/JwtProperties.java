package ru.dbocharov.course.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties (
        String issuer,
        String audience,
        String internalAudience,
        Resource publicKey
) {}
