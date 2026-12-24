package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.mapper.GradeMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradeService {
    private final GradeActions gradeActions;
    private final GradeMapper gradeMapper;

    public GradeResponse getGradeBySubmissionId(UUID submissionID) {
        return gradeMapper.map(gradeActions.findGradeBySubmissionId(submissionID));
    }
}
