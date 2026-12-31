package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.exception.NoSuchAssignmentException;
import ru.dbocharov.assessment.repository.AssignmentRepository;
import ru.dbocharov.assessment.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.assignment;

@ExtendWith(MockitoExtension.class)
class AssignmentActionsTest {
    @Mock AssignmentRepository assignments;
    @Mock OutboxEventRepository outbox;
    AssignmentActions actions;
    Assignment assignment;
    JsonMapper json;

    @BeforeEach
    void setUp() {
        json = JsonMapper.builder().findAndAddModules().build();
        actions = new AssignmentActions(assignments, outbox, json);
        assignment = assignment(AssignmentStatus.DRAFT, Instant.now());
        when(assignments.findForUpdateById(assignment.getId())).thenReturn(Optional.of(assignment));
    }

    @Test
    @DisplayName("Публикация создаёт событие с состоянием задания и общим eventId")
    void publishCreatesCompleteEventAfterLockingAssignment() {
        when(assignments.save(assignment)).thenReturn(assignment);
        assertThat(actions.publishAssignment(assignment.getId())).isSameAs(assignment);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.PUBLISHED);
        var capture = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outbox).save(capture.capture());
        var event = capture.getValue();
        var body = json.readTree(event.getPayload());
        assertThat(event.getTopic()).isEqualTo("education.assignment.v1");
        assertThat(event.getMessageKey()).isEqualTo(assignment.getId().toString());
        assertThat(body.get("eventId").asString()).isEqualTo(event.getEventId().toString());
        assertThat(body.get("type").asString()).isEqualTo("AssignmentPublished");
        assertThat(body.get("schemaVersion").asInt()).isEqualTo(1);
        assertThat(body.get("aggregateId").asString()).isEqualTo(assignment.getId().toString());
        assertThat(body.get("aggregateVersion").asInt()).isEqualTo(1);
        assertThat(Instant.parse(body.get("occurredAt").asString())).isEqualTo(event.getCreatedAt());
        assertThat(body.get("payload").get("assignmentId").asString()).isEqualTo(assignment.getId().toString());
        assertThat(body.get("payload").get("courseId").asString()).isEqualTo(assignment.getCourseId().toString());
        assertThat(body.get("payload").get("maxPoints").asInt()).isEqualTo(assignment.getMaxPoints());
        assertThat(event.getPublishedAt()).isNull();
        var order = inOrder(assignments, outbox);
        order.verify(assignments).findForUpdateById(assignment.getId());
        order.verify(outbox).save(any());
        order.verify(assignments).save(assignment);
    }

    @Test
    @DisplayName("Повтор публикации не создаёт второе событие")
    void publishedAssignmentDoesNotCreateAnotherEvent() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assertThat(actions.publishAssignment(assignment.getId())).isSameAs(assignment);
        verifyNoInteractions(outbox);
        verify(assignments, never()).save(any());
    }

    @Test
    @DisplayName("Публикация отсутствующего задания не создаёт outbox")
    void missingAssignmentDoesNotCreateEvent() {
        when(assignments.findForUpdateById(assignment.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> actions.publishAssignment(assignment.getId())).isInstanceOf(NoSuchAssignmentException.class);
        verifyNoInteractions(outbox);
        verify(assignments, never()).save(any());
    }
}
