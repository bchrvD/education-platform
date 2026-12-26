package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dbocharov.assessment.entity.*;
import ru.dbocharov.assessment.exception.*;
import ru.dbocharov.assessment.repository.AssignmentRepository;
import ru.dbocharov.assessment.repository.IdempotencyRepository;
import ru.dbocharov.assessment.repository.SubmissionRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.assignment;
import static ru.dbocharov.assessment.support.SubmissionFixtures.submission;

@ExtendWith(MockitoExtension.class)
class SubmissionActionsTest {
    @Mock SubmissionRepository submissions;
    @Mock AssignmentRepository assignments;
    @Mock IdempotencyRepository idempotencies;
    SubmissionActions actions;
    Assignment assignment;
    UUID studentId;
    UUID key;
    IdempotencyId id;

    @BeforeEach
    void setUp() {
        actions = new SubmissionActions(submissions, assignments, idempotencies);
        assignment = assignment(AssignmentStatus.PUBLISHED, Instant.now().plusSeconds(3600));
        studentId = UUID.randomUUID();
        key = UUID.randomUUID();
        id = new IdempotencyId(studentId, assignment.getId(), key);
        when(assignments.findForUpdateById(assignment.getId())).thenReturn(Optional.of(assignment));
    }

    @Test
    @DisplayName("Блокировка предшествует сохранению сдачи и ключа")
    void newSubmissionPersistsMatchingIdempotencyAfterAcquiringLock() {
        var stored = submission(assignment, studentId, "Answer");
        when(submissions.save(any(Submission.class))).thenReturn(stored);
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var result = actions.submitAssignment(studentId, assignment.getId(), key, "Answer");
        Instant after = Instant.now();

        assertThat(result).isSameAs(stored);
        var capture = ArgumentCaptor.forClass(Submission.class);
        verify(submissions).save(capture.capture());
        assertThat(capture.getValue().getStudentId()).isEqualTo(studentId);
        assertThat(capture.getValue().getAssignment()).isSameAs(assignment);
        assertThat(capture.getValue().getAnswer()).isEqualTo("Answer");
        assertThat(capture.getValue().getSubmittedAt()).isBetween(before, after);
        assertThat(capture.getValue().getSubmittedAt().getNano() % 1000).isZero();
        var record = ArgumentCaptor.forClass(Idempotency.class);
        verify(idempotencies).save(record.capture());
        assertThat(record.getValue().getId()).isEqualTo(id);
        assertThat(record.getValue().getSubmission()).isSameAs(stored);
        assertThat(record.getValue().getResponseStatus()).isEqualTo((short) 201);
        var order = inOrder(assignments, idempotencies, submissions);
        order.verify(assignments).findForUpdateById(assignment.getId());
        order.verify(idempotencies).findById(id);
        order.verify(submissions).findByStudentIdAndAssignment(studentId, assignment);
        order.verify(submissions).save(any(Submission.class));
        order.verify(idempotencies).save(any(Idempotency.class));
    }

    @Test
    @DisplayName("Повтор после дедлайна не создаёт новых записей")
    void identicalReplayWorksAfterDeadlineWithoutWriting() {
        org.springframework.test.util.ReflectionTestUtils.setField(assignment, "deadline", Instant.now().minusSeconds(60));
        var stored = submission(assignment, studentId, "Original\nanswer");
        when(idempotencies.findById(id)).thenReturn(Optional.of(new Idempotency(id, stored, (short) 201, Instant.now())));
        assertThat(actions.submitAssignment(studentId, assignment.getId(), key, "Original\nanswer")).isSameAs(stored);
        verifyNoInteractions(submissions);
        verify(idempotencies, never()).save(any());
    }

    @Test
    @DisplayName("Изменённый ответ с прежним ключом вызывает конфликт")
    void reusedKeyWithChangedAnswerConflicts() {
        var stored = submission(assignment, studentId, "Answer");
        when(idempotencies.findById(id)).thenReturn(Optional.of(new Idempotency(id, stored, (short) 201, Instant.now())));
        assertThatThrownBy(() -> actions.submitAssignment(studentId, assignment.getId(), key, "Answer "))
                .isInstanceOf(IdempotencyKeyConflictException.class);
        verifyNoInteractions(submissions);
        verify(idempotencies, never()).save(any());
    }

    @Test
    @DisplayName("Новый ключ для существующей сдачи вызывает конфликт")
    void anotherKeyForExistingSubmissionConflicts() {
        when(submissions.findByStudentIdAndAssignment(studentId, assignment))
                .thenReturn(Optional.of(submission(assignment, studentId, "Old")));
        assertThatThrownBy(() -> actions.submitAssignment(studentId, assignment.getId(), key, "New"))
                .isInstanceOf(SubmissionAlreadyExistsException.class);
        verify(submissions, never()).save(any());
        verify(idempotencies, never()).save(any());
    }

    @Test
    @DisplayName("Просроченная сдача не сохраняется")
    void expiredNewSubmissionDoesNotWrite() {
        org.springframework.test.util.ReflectionTestUtils.setField(assignment, "deadline", Instant.now().minusSeconds(60));
        assertThatThrownBy(() -> actions.submitAssignment(studentId, assignment.getId(), key, "Answer"))
                .isInstanceOf(DeadlineExpiredException.class);
        verify(submissions, never()).save(any());
        verify(idempotencies, never()).save(any());
    }

    @Test
    @DisplayName("Сдача черновика не сохраняется")
    void draftSubmissionDoesNotWrite() {
        assignment.setStatus(AssignmentStatus.DRAFT);
        assertThatThrownBy(() -> actions.submitAssignment(studentId, assignment.getId(), key, "Answer"))
                .isInstanceOf(AssignmentIsNotPublishedException.class);
        verifyNoInteractions(submissions);
    }

    @Test
    @DisplayName("Без задания ключ не ищется и сдача не сохраняется")
    void missingAssignmentDoesNotLookUpKeyOrWrite() {
        when(assignments.findForUpdateById(assignment.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> actions.submitAssignment(studentId, assignment.getId(), key, "Answer"))
                .isInstanceOf(NoSuchAssignmentException.class);
        verifyNoInteractions(submissions, idempotencies);
    }
}
