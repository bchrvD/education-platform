package ru.dbocharov.assessment.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.dto.SubmissionResponse;
import ru.dbocharov.assessment.entity.Submission;


@RequiredArgsConstructor
@Component
public class SubmissionMapper {

    public SubmissionResponse map(Submission from,  GradeResponse grade) {
        return new SubmissionResponse(
                from.getId(),
                from.getAssignment().getId(),
                from.getStudentId(),
                from.getAnswer(),
                from.getSubmittedAt(),
                grade
        );
    }
}
