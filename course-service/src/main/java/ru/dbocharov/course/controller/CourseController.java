package ru.dbocharov.course.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.course.api.CoursesApi;
import ru.dbocharov.course.api.MyCoursesApi;
import ru.dbocharov.course.dto.CoursePageResponse;
import ru.dbocharov.course.dto.CourseResponse;
import ru.dbocharov.course.dto.CreateCourseRequest;
import ru.dbocharov.course.dto.UpdateCourseRequest;
import ru.dbocharov.course.security.CurrentUser;
import ru.dbocharov.course.security.CurrentUserProvider;
import ru.dbocharov.course.service.CourseService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CourseController implements CoursesApi, MyCoursesApi {

    private final CourseService courseService;
    private final CurrentUserProvider currentUserProvider;

    @Override
    public ResponseEntity<CourseResponse> createCourse(CreateCourseRequest createCourseRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(
                currentUserProvider.get().id(),
                createCourseRequest)
        );
    }

    @Override
    public ResponseEntity<CourseResponse> getCourse(UUID id) {
        CurrentUser currentUser = currentUserProvider.get();
        return ResponseEntity.ok(courseService.getCourseById(
                id,
                currentUser.id(),
                currentUser.isTeacher())
        );
    }

    @Override
    public ResponseEntity<CoursePageResponse> listPublishedCourses(Integer page, Integer size) {
        return ResponseEntity.ok(courseService.getPublishedCourses(page, size));
    }

    @Override
    public ResponseEntity<CourseResponse> publishCourse(UUID id) {
        return ResponseEntity.ok(courseService.publishCourse(id, currentUserProvider.get().id()));
    }

    @Override
    public ResponseEntity<CourseResponse> updateCourse(UUID id, UpdateCourseRequest updateCourseRequest) {
        return ResponseEntity.ok(courseService.updateCourseById(id, currentUserProvider.get().id(), updateCourseRequest));
    }

    @Override
    public ResponseEntity<CoursePageResponse> listMyEnrolledCourses(Integer page, Integer size) {
        return ResponseEntity.ok(courseService.getMyCourses(currentUserProvider.get().id(), page, size));
    }

    @Override
    public ResponseEntity<CoursePageResponse> listMyTeachingCourses(Integer page, Integer size) {
        return ResponseEntity.ok(courseService.getMyTeachingCourses(currentUserProvider.get().id(), page, size));
    }
}
