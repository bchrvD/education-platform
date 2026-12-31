package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.GradeSubmissionRequest;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.exception.*;
import ru.dbocharov.assessment.mapper.GradeMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.*;

@ExtendWith(MockitoExtension.class)
class GradeServiceTest {
    @Mock GradeActions grades;
    @Mock SubmissionActions submissions;
    @Mock CourseClient course;
    GradeService service;
    Submission submission;
    UUID teacherId;

    @BeforeEach
    void setUp() {
        service = new GradeService(grades, submissions, new GradeMapper(), course);
        teacherId = UUID.randomUUID();
        submission = submission(assignment(AssignmentStatus.PUBLISHED, Instant.now().minusSeconds(60)),
                UUID.randomUUID(), "Answer");
        when(submissions.getSubmissionById(submission.getId())).thenReturn(submission);
    }

    @ParameterizedTest(name = "{displayName}: баллы {0}")
    @ValueSource(ints = {0, 20})
    @DisplayName("Первая оценка на границах диапазона возвращает 201")
    void firstGradeAcceptsBoundaryPointsAndReturns201(int points) {
        allowOwner();
        when(grades.saveGradeAndPublishGradeChangeEvent(any())).thenAnswer(call -> {
            Grade grade = call.getArgument(0);
            ReflectionTestUtils.setField(grade, "id", UUID.randomUUID());
            return grade;
        });
        Instant before = Instant.now();
        var result = service.gradeSubmission(teacherId, submission.getId(), request(points, 0, "Good"));
        assertThat(result.getStatusCode().value()).isEqualTo(201);
        var body = result.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getGradeId()).isNotNull();
        assertThat(body.getSubmissionId()).isEqualTo(submission.getId());
        assertThat(body.getGraderId()).isEqualTo(teacherId);
        assertThat(body.getVersion()).isEqualTo(1);
        assertThat(body.getPoints()).isEqualTo(points);
        assertThat(body.getFeedback()).isEqualTo("Good");
        assertThat(body.getGradedAt()).isBetween(before, Instant.now());
        var capture = ArgumentCaptor.forClass(Grade.class);
        verify(grades).saveGradeAndPublishGradeChangeEvent(capture.capture());
        assertThat(capture.getValue().getSubmission()).isSameAs(submission);
        var order = inOrder(course, grades);
        order.verify(course).getAccess(submission.getAssignment().getCourseId(), teacherId);
        order.verify(grades).findGradeBySubmissionId(submission.getId());
        order.verify(grades).saveGradeAndPublishGradeChangeEvent(any());
    }

    @ParameterizedTest(name = "{displayName}: комментарий {0}")
    @NullSource
    @ValueSource(strings = {"Updated"})
    @DisplayName("Изменение оценки обновляет автора и версию и возвращает 200")
    void updateReplacesGradeStateAndReturns200(String feedback) {
        allowOwner();
        Grade existing = grade(submission, 15);
        when(grades.findGradeBySubmissionId(submission.getId())).thenReturn(existing);
        when(grades.saveGradeAndPublishGradeChangeEvent(existing)).thenReturn(existing);
        Instant before = Instant.now();
        var result = service.gradeSubmission(teacherId, submission.getId(), request(18, 1, feedback));
        assertThat(result.getStatusCode().value()).isEqualTo(200);
        var body = result.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getGradeId()).isEqualTo(existing.getId());
        assertThat(body.getPoints()).isEqualTo(18);
        assertThat(body.getVersion()).isEqualTo(2);
        assertThat(body.getGraderId()).isEqualTo(teacherId);
        assertThat(body.getFeedback()).isEqualTo(feedback);
        assertThat(body.getGradedAt()).isBetween(before, Instant.now());
        verify(grades).saveGradeAndPublishGradeChangeEvent(existing);
    }

    @ParameterizedTest(name = "{displayName}: версия {0}")
    @ValueSource(ints = {1, 5})
    @DisplayName("Первая оценка отклоняется при ненулевой ожидаемой версии")
    void firstGradeRejectsNonzeroExpectedVersion(int expectedVersion) {
        allowOwner();
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(10, expectedVersion, null)))
                .isInstanceOf(NotExpectedGradeVersionException.class);
        verify(grades, never()).saveGradeAndPublishGradeChangeEvent(any());
    }

    @ParameterizedTest(name = "{displayName}: версия {0}")
    @ValueSource(ints = {0, 2})
    @DisplayName("Несовпадение версии оставляет оценку без изменений")
    void updateRejectsVersionMismatchWithoutChangingGrade(int expectedVersion) {
        allowOwner();
        Grade existing = grade(submission, 15);
        UUID previousGrader = existing.getGraderId();
        Instant previousTime = existing.getGradedAt();
        when(grades.findGradeBySubmissionId(submission.getId())).thenReturn(existing);
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(18, expectedVersion, "New")))
                .isInstanceOf(NotExpectedGradeVersionException.class);
        assertThat(existing.getPoints()).isEqualTo(15);
        assertThat(existing.getVersion()).isEqualTo(1);
        assertThat(existing.getFeedback()).isEqualTo("Feedback");
        assertThat(existing.getGraderId()).isEqualTo(previousGrader);
        assertThat(existing.getGradedAt()).isEqualTo(previousTime);
        verify(grades, never()).saveGradeAndPublishGradeChangeEvent(any());
    }

    @ParameterizedTest(name = "{displayName}: баллы {0}")
    @NullSource
    @ValueSource(ints = {-1, 21})
    @DisplayName("Некорректные баллы отклоняются до обращения к оценкам")
    void invalidPointsDoNotReadOrWriteGrade(Integer points) {
        allowOwner();
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(points, 0, null)))
                .isInstanceOf(NotValidRequestException.class);
        verifyNoInteractions(grades);
    }

    @ParameterizedTest(name = "{displayName}: существует={0}, владелец={1}, опубликован={2}")
    @CsvSource({"false,false,false", "true,false,false", "true,false,true", "true,true,false"})
    @DisplayName("Отказ Course прерывает оценивание до проверки баллов")
    void deniedCourseAccessStopsGrading(boolean exists, boolean owner, boolean published) {
        when(course.getAccess(submission.getAssignment().getCourseId(), teacherId))
                .thenReturn(new CourseAccessResponse(exists, published, owner, false));
        Class<? extends RuntimeException> expected = !exists ? NoSuchCourseException.class
                : !owner ? AccessDeniedException.class : CourseIsNotPublishedException.class;
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(21, 0, null)))
                .isInstanceOf(expected);
        verifyNoInteractions(grades);
    }

    @Test
    @DisplayName("Отсутствие сдачи прерывает проверку доступа и запись")
    void missingSubmissionStopsGrading() {
        when(submissions.getSubmissionById(submission.getId())).thenThrow(new NoSuchSubmissionException("Missing"));
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(10, 0, null)))
                .isInstanceOf(NoSuchSubmissionException.class);
        verifyNoInteractions(course, grades);
    }

    @Test
    @DisplayName("Недоступность Course предотвращает запись оценки")
    void courseOutageStopsGrading() {
        when(course.getAccess(submission.getAssignment().getCourseId(), teacherId))
                .thenThrow(new UnexpectedBehaviourExternalService("Unavailable"));
        assertThatThrownBy(() -> service.gradeSubmission(teacherId, submission.getId(), request(10, 0, null)))
                .isInstanceOf(UnexpectedBehaviourExternalService.class);
        verifyNoInteractions(grades);
    }

    private void allowOwner() {
        when(course.getAccess(submission.getAssignment().getCourseId(), teacherId))
                .thenReturn(new CourseAccessResponse(true, true, true, false));
    }

    private GradeSubmissionRequest request(Integer points, int version, String feedback) {
        return new GradeSubmissionRequest(points, version).feedback(feedback);
    }
}
