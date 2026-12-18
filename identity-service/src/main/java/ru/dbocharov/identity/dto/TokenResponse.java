package ru.dbocharov.identity.dto;

public record TokenResponse(
        String accessToken,
        String refreshToken) {
}
