package ru.dbocharov.assessment.client.courseClient;

public record CourseAccessResponse(
        boolean exists,
        boolean published,
        boolean isOwner,
        boolean enrolled
) {}
