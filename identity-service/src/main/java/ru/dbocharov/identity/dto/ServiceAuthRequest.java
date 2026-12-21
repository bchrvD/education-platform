package ru.dbocharov.identity.dto;

import jakarta.validation.constraints.NotBlank;

/*
* Запрос на аутентификацию от внутренних сервисов
* */
public record ServiceAuthRequest(
        @NotBlank String clientId,
        @NotBlank String clientSecret
) {}
