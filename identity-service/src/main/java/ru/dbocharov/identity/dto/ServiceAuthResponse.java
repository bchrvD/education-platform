package ru.dbocharov.identity.dto;

public record ServiceAuthResponse(
        String accessToken,
        long expiresIn
) {
}
