package ru.dbocharov.identity.dto;

import ru.dbocharov.identity.entity.Role;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id,
                           String email,
                           String displayName,
                           Role role,
                           boolean enabled,
                           Instant createdAt) {
}
