package ru.dbocharov.assessment.dto;

import java.time.Instant;
import java.util.UUID;

public record AssignmentPublished(
        UUID eventId,
        EventType type,
        int schemaVersion,
        Instant occurredAt,
        UUID aggregateId,
        int aggregateVersion,
        AssignmentPublishedPayload payload
) {
}
