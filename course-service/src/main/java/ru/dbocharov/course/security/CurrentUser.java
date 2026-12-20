package ru.dbocharov.course.security;

import java.util.UUID;

public record CurrentUser(UUID id, boolean isTeacher) {
}
