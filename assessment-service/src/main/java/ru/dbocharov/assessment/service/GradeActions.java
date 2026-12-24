package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.repository.GradeRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradeActions {
    private final GradeRepository gradeRepository;

    Grade findGradeBySubmissionId(UUID submissionId){
        return gradeRepository.findBySubmissionId(submissionId).orElse(null);
    }
}
