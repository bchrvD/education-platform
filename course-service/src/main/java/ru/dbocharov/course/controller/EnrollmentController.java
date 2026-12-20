package ru.dbocharov.course.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.course.api.EnrollmentsApi;
import ru.dbocharov.course.dto.EnrollmentPageResponse;
import ru.dbocharov.course.dto.EnrollmentResponse;
import ru.dbocharov.course.security.CurrentUserProvider;
import ru.dbocharov.course.service.EnrollmentResult;
import ru.dbocharov.course.service.EnrollmentService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EnrollmentController implements EnrollmentsApi {
    private final CurrentUserProvider currentUserProvider;
    private final EnrollmentService enrollmentService;

    @Override
    public ResponseEntity<EnrollmentResponse> enrollInCourse(UUID courseId) {
        EnrollmentResult result = enrollmentService.enrollInCourse(currentUserProvider.get().id(), courseId);
        return result.created() ? ResponseEntity.status(HttpStatus.CREATED).body(result.enrollment()) :
                ResponseEntity.ok(result.enrollment());
    }

    @Override
    public ResponseEntity<EnrollmentPageResponse> listCourseEnrollments(UUID courseId, Integer page, Integer size) {
        return ResponseEntity.ok(enrollmentService.getListCourseEnrollments(currentUserProvider.get().id(), courseId, page, size));
    }
}
