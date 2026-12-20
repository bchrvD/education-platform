package ru.dbocharov.course.service;

import ru.dbocharov.course.dto.EnrollmentResponse;

public record EnrollmentResult(
        EnrollmentResponse enrollment,
        boolean created
) {}