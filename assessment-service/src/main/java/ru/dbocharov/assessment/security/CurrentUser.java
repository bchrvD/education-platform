package ru.dbocharov.assessment.security;

import java.util.UUID;

public record CurrentUser(UUID id, boolean isTeacher) {
}
