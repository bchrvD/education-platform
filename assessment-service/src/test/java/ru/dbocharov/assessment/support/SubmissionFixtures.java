package ru.dbocharov.assessment.support;

import org.springframework.test.util.ReflectionTestUtils;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.Submission;

import java.time.Instant;
import java.util.UUID;

public final class SubmissionFixtures {
    private SubmissionFixtures() {}

    public static Assignment assignment(AssignmentStatus status, Instant deadline) {
        Assignment assignment = new Assignment(UUID.randomUUID(), "Java", "Explain List", 20, deadline);
        ReflectionTestUtils.setField(assignment, "id", UUID.randomUUID());
        assignment.setStatus(status);
        return assignment;
    }

    public static Submission submission(Assignment assignment, UUID studentId, String answer) {
        Submission submission = new Submission(assignment, studentId, answer, Instant.parse("2026-01-01T10:00:00Z"));
        ReflectionTestUtils.setField(submission, "id", UUID.randomUUID());
        return submission;
    }

    public static Grade grade(Submission submission, int points) {
        Grade grade = new Grade(submission, UUID.randomUUID(), points, "Feedback", Instant.parse("2026-01-02T10:00:00Z"));
        ReflectionTestUtils.setField(grade, "id", UUID.randomUUID());
        return grade;
    }
}
