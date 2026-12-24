package ru.dbocharov.assessment.dto;

import java.util.UUID;

public record AssignmentPublishedPayload(
        UUID assignmentId,
        UUID courseId,
        int maxPoints
) {}
