package ru.dbocharov.assessment.dto;

import java.time.Instant;
import java.util.UUID;

public record GradeChanged(
        UUID eventId,
        EventType type,
        int schemaVersion,
        Instant occurredAt,
        UUID aggregateId,
        int aggregateVersion,
        GradeChangePayload payload
) {}
