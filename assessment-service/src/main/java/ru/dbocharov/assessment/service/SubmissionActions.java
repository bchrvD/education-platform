package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.entity.*;
import ru.dbocharov.assessment.exception.*;
import ru.dbocharov.assessment.repository.AssignmentRepository;
import ru.dbocharov.assessment.repository.IdempotencyRepository;
import ru.dbocharov.assessment.repository.SubmissionRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionActions {
    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final IdempotencyRepository idempotencyRepository;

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

    @Transactional
    public Submission submitAssignment(UUID userId, UUID assignmentId, UUID idempotencyKey, String answer) {
        IdempotencyId idempotencyId = new IdempotencyId(userId, assignmentId, idempotencyKey);
        Assignment assignment = assignmentRepository.findForUpdateById(assignmentId).orElseThrow(() -> new NoSuchAssignmentException("Assignment %s does not exists".formatted(assignmentId)));
        Optional<Idempotency> idempotencyOptional = idempotencyRepository.findById(idempotencyId);
        if (idempotencyOptional.isPresent()){
            Submission currentSub = idempotencyOptional.get().getSubmission();
            if (currentSub.getAnswer().equals(answer)) return currentSub;
            else throw new IdempotencyKeyConflictException("Idempotency key уже использован с другим ответом");
        }
         else {
            if (!assignment.getStatus().equals(AssignmentStatus.PUBLISHED)) throw new AssignmentIsNotPublishedException("Assignment %s is not publish".formatted(assignmentId));
            if (submissionRepository.findByStudentIdAndAssignment(userId, assignment).isPresent()) throw new SubmissionAlreadyExistsException("Submission already exists");
            Instant now = Instant.now();
            if (now.isAfter(assignment.getDeadline())) throw new DeadlineExpiredException("Ошибка сдачи. Дедлайн задания %s истек".formatted(assignmentId));
            Submission submission = new Submission(
                    assignment,
                    userId,
                    answer,
                    now.truncatedTo(ChronoUnit.MICROS)
            );

            Submission savedSubmission = submissionRepository.save(submission);
            Idempotency idempotency = new Idempotency(idempotencyId, savedSubmission, (short)201, now);
            idempotencyRepository.save(idempotency);
            return savedSubmission;
        }
    }

    public Submission getSubmissionById(UUID submissionId) {
        return submissionRepository.findById(submissionId).orElseThrow(()->new NoSuchSubmissionException("Нет сдачи с id %s".formatted(submissionId)));
    }
}
