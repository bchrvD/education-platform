package ru.dbocharov.course.outbox.dto;

import java.time.Instant;
import java.util.UUID;

public record EnrollmentCreated(
        UUID eventId,
        EventType type,
        int schemaVersion,
        Instant occurredAt,
        UUID aggregateId,
        int aggregateVersion,
        EnrollmentCreatedPayload payload
) {}