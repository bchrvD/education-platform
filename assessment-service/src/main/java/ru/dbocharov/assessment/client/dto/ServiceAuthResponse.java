package ru.dbocharov.assessment.client.dto;

public record ServiceAuthResponse(
        String accessToken,
        long expiresIn
) {}
