package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.SubmitAssignmentRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.exception.NoSuchSubmissionException;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;
import ru.dbocharov.assessment.mapper.GradeMapper;
import ru.dbocharov.assessment.mapper.SubmissionMapper;
import ru.dbocharov.assessment.mapper.SubmissionPage2SubmissionPageResponseMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.*;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {
    @Mock CourseClient courseClient;
    @Mock AssignmentActions assignmentActions;
    @Mock SubmissionActions submissionActions;
    @Mock GradeActions gradeActions;

    SubmissionService service;
    UUID studentId;
    Assignment assignment;

    @BeforeEach
    void setUp() {
        var mapper = new SubmissionMapper();
        service = new SubmissionService(courseClient, assignmentActions, submissionActions, gradeActions,
                mapper, new SubmissionPage2SubmissionPageResponseMapper(mapper), new GradeMapper());
        studentId = UUID.randomUUID();
        assignment = assignment(AssignmentStatus.PUBLISHED, Instant.now().plusSeconds(3600));
        when(assignmentActions.getCourseIdByAssignmentId(assignment.getId())).thenReturn(assignment.getCourseId());
    }

    @Test
    @DisplayName("Своя сдача содержит текущую оценку")
    void getOwnSubmissionIncludesCurrentGrade() {
        allowStudent();
        var submission = submission(assignment, studentId, "My answer");
        var grade = grade(submission, 0);
        when(assignmentActions.findById(assignment.getId())).thenReturn(assignment);
        when(submissionActions.findSubmissionByStudentIdAndAssignment(studentId, assignment)).thenReturn(submission);
        when(gradeActions.findGradeBySubmissionId(submission.getId())).thenReturn(grade);

        var result = service.getSubmission(studentId, assignment.getId());

        assertThat(result.getId()).isEqualTo(submission.getId());
        assertThat(result.getStudentId()).isEqualTo(studentId);
        assertThat(result.getGrade().getPoints()).isZero();
        assertThat(result.getGrade().getSubmissionId()).isEqualTo(submission.getId());
    }

    @Test
    @DisplayName("Непроверенная сдача возвращается без оценки")
    void getOwnSubmissionWithoutGradeReturnsNullGrade() {
        allowStudent();
        var submission = submission(assignment, studentId, "Answer");
        when(assignmentActions.findById(assignment.getId())).thenReturn(assignment);
        when(submissionActions.findSubmissionByStudentIdAndAssignment(studentId, assignment)).thenReturn(submission);
        assertThat(service.getSubmission(studentId, assignment.getId()).getGrade()).isNull();
    }

    @Test
    @DisplayName("Студент не может прочитать сдачу черновика")
    void getOwnSubmissionRejectsDraft() {
        allowStudent();
        assignment.setStatus(AssignmentStatus.DRAFT);
        when(assignmentActions.findById(assignment.getId())).thenReturn(assignment);
        assertThatThrownBy(() -> service.getSubmission(studentId, assignment.getId()))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(submissionActions, gradeActions);
    }

    @Test
    @DisplayName("Отсутствие своей сдачи передаётся вызывающему коду")
    void getOwnSubmissionPropagatesMissingSubmission() {
        allowStudent();
        when(assignmentActions.findById(assignment.getId())).thenReturn(assignment);
        when(submissionActions.findSubmissionByStudentIdAndAssignment(studentId, assignment))
                .thenThrow(new NoSuchSubmissionException("Missing"));
        assertThatThrownBy(() -> service.getSubmission(studentId, assignment.getId()))
                .isInstanceOf(NoSuchSubmissionException.class);
        verifyNoInteractions(gradeActions);
    }

    static Stream<CourseAccessResponse> deniedStudentAccess() {
        return Stream.of(new CourseAccessResponse(true, false, false, true),
                new CourseAccessResponse(true, true, false, false));
    }

    @ParameterizedTest(name = "{displayName}: вариант {index}")
    @MethodSource("deniedStudentAccess")
    @DisplayName("Доступ закрыт без записи на курс или публикации")
    void studentEndpointsRejectMissingEnrollmentOrUnpublishedCourse(CourseAccessResponse access) {
        when(courseClient.getAccess(assignment.getCourseId(), studentId)).thenReturn(access);
        assertThatThrownBy(() -> service.getSubmission(studentId, assignment.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.submitAssignment(studentId, assignment.getId(), UUID.randomUUID(),
                new SubmitAssignmentRequest("Answer"))).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(submissionActions, gradeActions);
    }

    @Test
    @DisplayName("Список загружает оценки страницы и сохраняет пагинацию")
    void listUsesOnlyPageSubmissionIdsAndPreservesMetadata() {
        when(courseClient.getAccess(assignment.getCourseId(), studentId))
                .thenReturn(new CourseAccessResponse(true, false, true, false));
        when(assignmentActions.findById(assignment.getId())).thenReturn(assignment);
        var first = submission(assignment, UUID.randomUUID(), "First");
        var second = submission(assignment, UUID.randomUUID(), "Second");
        var grade = grade(second, 15);
        when(submissionActions.findSubmissionsByAssignmentId(assignment, 1, 2))
                .thenReturn(new PageImpl<>(List.of(first, second), PageRequest.of(1, 2), 5));
        when(gradeActions.findGradesGropedBySubmissionIds(List.of(first.getId(), second.getId())))
                .thenReturn(Map.of(second.getId(), grade));

        var result = service.getListAssignmentSubmissions(studentId, assignment.getId(), 1, 2);

        assertThat(result.getItems()).extracting(item -> item.getId()).containsExactly(first.getId(), second.getId());
        assertThat(result.getItems().getFirst().getGrade()).isNull();
        assertThat(result.getItems().get(1).getGrade().getPoints()).isEqualTo(15);
        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        verify(gradeActions).findGradesGropedBySubmissionIds(List.of(first.getId(), second.getId()));
    }

    @Test
    @DisplayName("Список недоступен чужому преподавателю")
    void listRejectsAnotherTeacher() {
        allowStudent();
        assertThatThrownBy(() -> service.getListAssignmentSubmissions(studentId, assignment.getId(), 0, 20))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(submissionActions, gradeActions);
    }

    @Test
    @DisplayName("Повтор сдачи возвращает исходный ответ без оценки")
    void submitReturnsOriginalSubmissionWithoutReadingCurrentGrade() {
        allowStudent();
        // A replay must work even when the deadline has already passed.
        assignment = assignmentWithSameIdAndExpiredDeadline(assignment);
        var existing = submission(assignment, studentId, "Original");
        var key = UUID.randomUUID();
        when(submissionActions.submitAssignment(studentId, assignment.getId(), key, "Original")).thenReturn(existing);

        var result = service.submitAssignment(studentId, assignment.getId(), key, new SubmitAssignmentRequest("Original"));

        assertThat(result.getSubmittedAt()).isEqualTo(existing.getSubmittedAt());
        assertThat(result.getGrade()).isNull();
        verifyNoInteractions(gradeActions);
        verify(assignmentActions, never()).findById(any());
    }

    @Test
    @DisplayName("Отсутствие курса прерывает все три операции")
    void missingCourseStopsAllThreeScenarios() {
        when(courseClient.getAccess(assignment.getCourseId(), studentId))
                .thenReturn(new CourseAccessResponse(false, false, false, false));
        assertThatThrownBy(() -> service.getSubmission(studentId, assignment.getId())).isInstanceOf(NoSuchCourseException.class);
        assertThatThrownBy(() -> service.getListAssignmentSubmissions(studentId, assignment.getId(), 0, 20)).isInstanceOf(NoSuchCourseException.class);
        assertThatThrownBy(() -> service.submitAssignment(studentId, assignment.getId(), UUID.randomUUID(), new SubmitAssignmentRequest("Answer")))
                .isInstanceOf(NoSuchCourseException.class);
        verifyNoInteractions(submissionActions, gradeActions);
    }

    @Test
    @DisplayName("Ошибка Course предотвращает сохранение сдачи")
    void courseOutagePreventsSubmissionWrite() {
        when(courseClient.getAccess(assignment.getCourseId(), studentId))
                .thenThrow(new UnexpectedBehaviourExternalService("Course unavailable"));
        assertThatThrownBy(() -> service.submitAssignment(studentId, assignment.getId(), UUID.randomUUID(), new SubmitAssignmentRequest("Answer")))
                .isInstanceOf(UnexpectedBehaviourExternalService.class);
        verifyNoInteractions(submissionActions);
    }

    private void allowStudent() {
        when(courseClient.getAccess(assignment.getCourseId(), studentId))
                .thenReturn(new CourseAccessResponse(true, true, false, true));
    }

    private Assignment assignmentWithSameIdAndExpiredDeadline(Assignment original) {
        org.springframework.test.util.ReflectionTestUtils.setField(original, "deadline", Instant.now().minusSeconds(60));
        return original;
    }
}
