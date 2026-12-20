package ru.dbocharov.course.cache;

import java.util.UUID;

public record CourseCacheInvalidation(UUID courseId) {
}
