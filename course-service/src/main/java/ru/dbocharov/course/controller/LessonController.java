package ru.dbocharov.course.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.course.api.LessonsApi;
import ru.dbocharov.course.dto.CreateLessonRequest;
import ru.dbocharov.course.dto.LessonResponse;
import ru.dbocharov.course.dto.UpdateLessonRequest;
import ru.dbocharov.course.security.CurrentUser;
import ru.dbocharov.course.security.CurrentUserProvider;
import ru.dbocharov.course.service.LessonService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class LessonController implements LessonsApi {

    private final CurrentUserProvider currentUserProvider;
    private final LessonService lessonService;

    @Override
    public ResponseEntity<LessonResponse> createLesson(UUID courseId, CreateLessonRequest createLessonRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lessonService.createLesson(courseId, createLessonRequest, currentUserProvider.get().id()));
    }

    @Override
    public ResponseEntity<List<LessonResponse>> listCourseLessons(UUID courseId) {
        CurrentUser currentUser = currentUserProvider.get();
        return ResponseEntity.ok(lessonService.getCourseLessons(courseId, currentUser.id(), currentUser.isTeacher()));
    }

    @Override
    public ResponseEntity<LessonResponse> updateLesson(UUID lessonId, UpdateLessonRequest updateLessonRequest) {
        return ResponseEntity.ok(lessonService.updateLesson(lessonId, currentUserProvider.get().id(), updateLessonRequest));
    }
}
