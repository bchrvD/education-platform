package ru.dbocharov.assessment.client.dto;

import jakarta.validation.constraints.NotBlank;

/*
* Запрос на аутентификацию в identity-service
* */
public record ServiceAuthRequest(
        @NotBlank String clientId,
        @NotBlank String clientSecret
) {}
