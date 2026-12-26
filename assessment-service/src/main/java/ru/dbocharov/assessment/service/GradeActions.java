package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.repository.GradeRepository;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GradeActions {
    private final GradeRepository gradeRepository;

    Grade findGradeBySubmissionId(UUID submissionId){
        return gradeRepository.findBySubmissionId(submissionId).orElse(null);
    }

    Map<UUID, Grade> findGradesGropedBySubmissionIds(Collection<UUID> submissionIds){
        return gradeRepository.findBySubmissionIdIn(submissionIds)
                .stream().collect(Collectors.toMap(
                        grade -> grade.getSubmission().getId(),
                        grade -> grade
                ));
    }
}
