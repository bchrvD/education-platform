package ru.dbocharov.identity.dto;

import jakarta.validation.constraints.NotNull;

public record ChangeEnabledRequest(@NotNull Boolean enabled) {
}