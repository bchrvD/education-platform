package ru.dbocharov.course.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.course.api.CoursesApi;
import ru.dbocharov.course.dto.CoursePageResponse;
import ru.dbocharov.course.dto.CourseResponse;
import ru.dbocharov.course.dto.CreateCourseRequest;
import ru.dbocharov.course.dto.UpdateCourseRequest;
import ru.dbocharov.course.service.CourseService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CourseController implements CoursesApi {

    private final CourseService courseService;

    @Override
    public ResponseEntity<CourseResponse> createCourse(CreateCourseRequest createCourseRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = ((JwtAuthenticationToken) auth).getToken();
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(userId, createCourseRequest));
    }

    @Override
    public ResponseEntity<CourseResponse> getCourse(UUID id) {
        return null;
    }

    @Override
    public ResponseEntity<CoursePageResponse> listPublishedCourses(Integer page, Integer size) {
        return null;
    }

    @Override
    public ResponseEntity<CourseResponse> publishCourse(UUID id) {
        return null;
    }

    @Override
    public ResponseEntity<CourseResponse> updateCourse(UUID id, UpdateCourseRequest updateCourseRequest) {
        return null;
    }
}
