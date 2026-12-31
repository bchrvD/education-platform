package ru.dbocharov.assessment.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.assessment.api.GradesApi;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.dto.GradeSubmissionRequest;
import ru.dbocharov.assessment.security.CurrentUserProvider;
import ru.dbocharov.assessment.service.GradeService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class GradeController implements GradesApi {

    private final CurrentUserProvider currentUserProvider;
    private final GradeService gradeService;
    @Override
    public ResponseEntity<GradeResponse> gradeSubmission(UUID id, GradeSubmissionRequest gradeSubmissionRequest) {
        return gradeService.gradeSubmission(currentUserProvider.get().id(), id, gradeSubmissionRequest);
    }
}
