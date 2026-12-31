package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.CreateAssignmentRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.exception.CourseIsNotPublishedException;
import ru.dbocharov.assessment.exception.NoSuchAssignmentException;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;
import ru.dbocharov.assessment.mapper.AssignmentMapper;
import ru.dbocharov.assessment.mapper.AssignmentPage2AssignmentPageResponseMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.assignment;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {
    @Mock CourseClient course;
    @Mock AssignmentActions actions;
    AssignmentService service;
    UUID userId;
    Assignment assignment;

    @BeforeEach
    void setUp() {
        var mapper = new AssignmentMapper();
        service = new AssignmentService(course, mapper, actions, new AssignmentPage2AssignmentPageResponseMapper(mapper));
        userId = UUID.randomUUID();
        assignment = assignment(AssignmentStatus.DRAFT, Instant.parse("2027-02-01T10:00:00Z"));
    }

    @Test
    @DisplayName("Владелец создаёт черновик задания в неопубликованном курсе")
    void ownerCreatesDraftInUnpublishedCourse() {
        allow(true, true, false);
        when(actions.save(any())).thenAnswer(call -> call.getArgument(0));
        var request = new CreateAssignmentRequest("Title", "Instructions", 20, assignment.getDeadline());
        var result = service.createAssignment(userId, assignment.getCourseId(), request);
        assertThat(result.getCourseId()).isEqualTo(assignment.getCourseId());
        assertThat(result.getTitle()).isEqualTo("Title");
        assertThat(result.getInstructions()).isEqualTo("Instructions");
        assertThat(result.getMaxPoints()).isEqualTo(20);
        assertThat(result.getDeadline()).isEqualTo(request.getDeadline());
        assertThat(result.getStatus().getValue()).isEqualTo("DRAFT");
        var order = inOrder(course, actions);
        order.verify(course).getAccess(assignment.getCourseId(), userId);
        order.verify(actions).save(any());
    }

    @ParameterizedTest(name = "{displayName}: владелец={0}")
    @CsvSource({"true,false", "false,true"})
    @DisplayName("Список выбирает доступные статусы и сохраняет пагинацию")
    void listSelectsVisibleStatusesAndPreservesPagination(boolean owner, boolean published) {
        allow(true, owner, published);
        var page = new PageImpl<>(List.of(assignment), PageRequest.of(1, 2), 5);
        if (owner) when(actions.getPublishAndDraftAssignmentsByCourse(eq(assignment.getCourseId()), any())).thenReturn(page);
        else when(actions.getPublishAssignmentsByCourse(eq(assignment.getCourseId()), any())).thenReturn(page);
        var result = service.getAssignmentsByCourse(userId, assignment.getCourseId(), 1, 2);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().getFirst().getId()).isEqualTo(assignment.getId());
        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        var capture = ArgumentCaptor.forClass(Pageable.class);
        if (owner) {
            verify(actions).getPublishAndDraftAssignmentsByCourse(eq(assignment.getCourseId()), capture.capture());
            verify(actions, never()).getPublishAssignmentsByCourse(any(), any());
        } else {
            verify(actions).getPublishAssignmentsByCourse(eq(assignment.getCourseId()), capture.capture());
            verify(actions, never()).getPublishAndDraftAssignmentsByCourse(any(), any());
        }
        assertThat(capture.getValue().getSort()).isEqualTo(Sort.by(Sort.Order.asc("id")));
    }

    @ParameterizedTest(name = "{displayName}: опубликован={0}, запись={1}")
    @CsvSource({"false,true", "true,false", "false,false"})
    @DisplayName("Без владения нужен опубликованный курс и запись на него")
    void listRejectsUnpublishedCourseOrMissingEnrollment(boolean published, boolean enrolled) {
        when(course.getAccess(assignment.getCourseId(), userId))
                .thenReturn(new CourseAccessResponse(true, published, false, enrolled));
        assertThatThrownBy(() -> service.getAssignmentsByCourse(userId, assignment.getCourseId(), 0, 20))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(actions);
    }

    @Test
    @DisplayName("Публикация проверяет Course до изменения задания")
    void publicationChecksCourseBeforeWriting() {
        allow(true, true, true);
        when(actions.getCourseIdByAssignmentId(assignment.getId())).thenReturn(assignment.getCourseId());
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        when(actions.publishAssignment(assignment.getId())).thenReturn(assignment);
        assertThat(service.publishAssignment(userId, assignment.getId()).getStatus().getValue()).isEqualTo("PUBLISHED");
        var order = inOrder(actions, course);
        order.verify(actions).getCourseIdByAssignmentId(assignment.getId());
        order.verify(course).getAccess(assignment.getCourseId(), userId);
        order.verify(actions).publishAssignment(assignment.getId());
    }

    @ParameterizedTest(name = "{displayName}: существует={0}, владелец={1}, опубликован={2}")
    @CsvSource({"false,false,false", "true,false,true", "true,true,false"})
    @DisplayName("Отказ доступа к курсу предотвращает публикацию")
    void deniedCourseAccessPreventsPublication(boolean exists, boolean owner, boolean published) {
        allow(exists, owner, published);
        when(actions.getCourseIdByAssignmentId(assignment.getId())).thenReturn(assignment.getCourseId());
        Class<? extends RuntimeException> expected = !exists ? NoSuchCourseException.class
                : !owner ? AccessDeniedException.class : CourseIsNotPublishedException.class;
        assertThatThrownBy(() -> service.publishAssignment(userId, assignment.getId())).isInstanceOf(expected);
        verify(actions, never()).publishAssignment(any());
    }

    @ParameterizedTest(name = "{displayName}: существует={0}")
    @CsvSource({"false,false", "true,false"})
    @DisplayName("Создание недоступно без курса или владения")
    void creationRequiresExistingCourseAndOwnership(boolean exists, boolean owner) {
        allow(exists, owner, true);
        assertThatThrownBy(() -> service.createAssignment(userId, assignment.getCourseId(),
                new CreateAssignmentRequest("Title", "Text", 20, assignment.getDeadline())))
                .isInstanceOf(exists ? AccessDeniedException.class : NoSuchCourseException.class);
        verifyNoInteractions(actions);
    }

    @Test
    @DisplayName("Отсутствующий курс не позволяет получить список")
    void missingCoursePreventsListing() {
        allow(false, false, false);
        assertThatThrownBy(() -> service.getAssignmentsByCourse(userId, assignment.getCourseId(), 0, 20))
                .isInstanceOf(NoSuchCourseException.class);
        verifyNoInteractions(actions);
    }

    @Test
    @DisplayName("Отсутствующее задание прерывает публикацию до вызова Course")
    void missingAssignmentStopsPublication() {
        when(actions.getCourseIdByAssignmentId(assignment.getId())).thenThrow(new NoSuchAssignmentException("Missing"));
        assertThatThrownBy(() -> service.publishAssignment(userId, assignment.getId())).isInstanceOf(NoSuchAssignmentException.class);
        verifyNoInteractions(course);
        verify(actions, never()).publishAssignment(any());
    }

    @Test
    @DisplayName("Недоступность Course предотвращает создание, список и публикацию")
    void courseOutageStopsAllAssignmentOperations() {
        when(course.getAccess(assignment.getCourseId(), userId)).thenThrow(new UnexpectedBehaviourExternalService("Unavailable"));
        when(actions.getCourseIdByAssignmentId(assignment.getId())).thenReturn(assignment.getCourseId());
        assertThatThrownBy(() -> service.createAssignment(userId, assignment.getCourseId(),
                new CreateAssignmentRequest("Title", "Text", 20, assignment.getDeadline())))
                .isInstanceOf(UnexpectedBehaviourExternalService.class);
        assertThatThrownBy(() -> service.getAssignmentsByCourse(userId, assignment.getCourseId(), 0, 20))
                .isInstanceOf(UnexpectedBehaviourExternalService.class);
        assertThatThrownBy(() -> service.publishAssignment(userId, assignment.getId()))
                .isInstanceOf(UnexpectedBehaviourExternalService.class);
        verify(actions, never()).save(any());
        verify(actions, never()).publishAssignment(any());
    }

    private void allow(boolean exists, boolean owner, boolean published) {
        when(course.getAccess(assignment.getCourseId(), userId))
                .thenReturn(new CourseAccessResponse(exists, published, owner, true));
    }
}
