package ru.dbocharov.assessment.dto;

import java.time.Instant;
import java.util.UUID;

public record GradeChangePayload(
        UUID gradeId,
        UUID graderId,
        UUID submissionId,
        UUID assignmentId,
        UUID courseId,
        UUID studentId,
        int maxPoints,
        Instant gradedAt,
        int points,
        String feedback,
        int version)
{}
