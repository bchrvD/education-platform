package ru.dbocharov.identity.dto;

public record ApiError(String code,
                       String message,
                       String traceId) {
}
