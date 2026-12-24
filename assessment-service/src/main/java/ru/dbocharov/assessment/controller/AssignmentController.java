package ru.dbocharov.assessment.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.assessment.api.AssignmentsApi;
import ru.dbocharov.assessment.dto.AssignmentPageResponse;
import ru.dbocharov.assessment.dto.AssignmentResponse;
import ru.dbocharov.assessment.dto.CreateAssignmentRequest;
import ru.dbocharov.assessment.security.CurrentUserProvider;
import ru.dbocharov.assessment.service.AssignmentService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AssignmentController implements AssignmentsApi {

    private final AssignmentService assignmentService;
    private final CurrentUserProvider currentUserProvider;

    @Override
    public ResponseEntity<AssignmentResponse> createAssignment(UUID courseId, CreateAssignmentRequest createAssignmentRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.createAssignment(currentUserProvider.get().id(), courseId, createAssignmentRequest));
    }

    @Override
    public ResponseEntity<AssignmentPageResponse> listCourseAssignments(UUID courseId, Integer page, Integer size) {
        return ResponseEntity.ok(assignmentService.getAssignmentsByCourse(currentUserProvider.get().id(), courseId, page, size));
    }

    @Override
    public ResponseEntity<AssignmentResponse> publishAssignment(UUID assignmentId) {
        return ResponseEntity.ok(assignmentService.publishAssignment(currentUserProvider.get().id(), assignmentId));
    }
}
