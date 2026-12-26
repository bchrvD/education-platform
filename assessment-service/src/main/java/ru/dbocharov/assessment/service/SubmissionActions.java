package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.exception.NoSuchSubmissionException;
import ru.dbocharov.assessment.repository.SubmissionRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionActions {
    private final SubmissionRepository submissionRepository;

    public Submission findSubmissionByStudentIdAndAssignment(UUID studentId, Assignment assignment){
        return submissionRepository.findByStudentIdAndAssignment(studentId, assignment)
                .orElseThrow(() -> new NoSuchSubmissionException("Submissions не была найдена. studentId %s, assignmentId %s".formatted(studentId, assignment.getId())));
    }

    public Page<Submission> findSubmissionsByAssignmentId(Assignment assignment, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("submittedAt"),
                        Sort.Order.desc("id")
                )
        );
        return submissionRepository.findAllByAssignment(assignment, pageable);
    }
}
