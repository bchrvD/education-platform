package ru.dbocharov.course.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.course.api.InternalApi;
import ru.dbocharov.course.dto.CourseAccessResponse;
import ru.dbocharov.course.service.CourseAccessResolver;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class InternalCourseController implements InternalApi {
    private final CourseAccessResolver courseAccessResolver;

    @Override
    public ResponseEntity<CourseAccessResponse> getCourseAccess(UUID courseId, UUID userId) {
        return ResponseEntity.ok(courseAccessResolver.resolveAccess(courseId, userId));
    }
}
