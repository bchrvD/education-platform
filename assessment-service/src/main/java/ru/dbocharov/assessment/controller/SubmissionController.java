package ru.dbocharov.assessment.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.assessment.api.SubmissionsApi;
import ru.dbocharov.assessment.dto.SubmissionPageResponse;
import ru.dbocharov.assessment.dto.SubmissionResponse;
import ru.dbocharov.assessment.dto.SubmitAssignmentRequest;
import ru.dbocharov.assessment.security.CurrentUserProvider;
import ru.dbocharov.assessment.service.SubmissionService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SubmissionController implements SubmissionsApi {
    private final CurrentUserProvider currentUserProvider;
    private final SubmissionService submissionService;

    @Override
    public ResponseEntity<SubmissionResponse> getMySubmission(UUID assignmentId) {
        return ResponseEntity.ok(submissionService.getSubmission(currentUserProvider.get().id(), assignmentId));
    }

    @Override
    public ResponseEntity<SubmissionPageResponse> listAssignmentSubmissions(UUID assignmentId, Integer page, Integer size) {
        return ResponseEntity.ok(submissionService.getListAssignmentSubmissions(currentUserProvider.get().id(), assignmentId, page, size));
    }

    @Override
    public ResponseEntity<SubmissionResponse> submitAssignment(UUID assignmentId, UUID idempotencyKey, SubmitAssignmentRequest submitAssignmentRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.submitAssignment(currentUserProvider.get().id(), assignmentId, idempotencyKey, submitAssignmentRequest));
    }
}
