package ru.dbocharov.course.outbox.dto;

import java.time.Instant;
import java.util.UUID;

public record EnrollmentCreatedPayload(
        UUID enrollmentId,
        UUID courseId,
        UUID studentId,
        Instant enrolledAt
) {}
