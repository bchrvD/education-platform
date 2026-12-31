package ru.dbocharov.assessment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.repository.GradeRepository;
import ru.dbocharov.assessment.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.dbocharov.assessment.support.SubmissionFixtures.*;

@ExtendWith(MockitoExtension.class)
class GradeActionsTest {
    @Mock GradeRepository grades;
    @Mock OutboxEventRepository outbox;
    JsonMapper json;
    GradeActions actions;
    Grade saved;

    @BeforeEach
    void setUp() {
        json = JsonMapper.builder().findAndAddModules().build();
        actions = new GradeActions(grades, outbox, json);
        saved = grade(submission(assignment(AssignmentStatus.PUBLISHED, Instant.now()), UUID.randomUUID(), "Answer"), 18);
        saved.setVersion(2);
    }

    @Test
    @DisplayName("Outbox содержит полное состояние сохранённой оценки")
    void eventUsesSavedGradeStateAndMatchingIdentifiers() {
        Grade input = new Grade(saved.getSubmission(), UUID.randomUUID(), 0, null, Instant.now());
        when(grades.save(input)).thenReturn(saved);
        assertThat(actions.saveGradeAndPublishGradeChangeEvent(input)).isSameAs(saved);
        var capture = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outbox).save(capture.capture());
        OutboxEvent event = capture.getValue();
        var body = json.readTree(event.getPayload());
        var payload = body.get("payload");
        var submission = saved.getSubmission();
        var assignment = submission.getAssignment();
        assertThat(event.getTopic()).isEqualTo("education.grade.v1");
        assertThat(event.getMessageKey()).isEqualTo(submission.getId().toString());
        assertThat(body.get("eventId").asString()).isEqualTo(event.getEventId().toString());
        assertThat(body.get("type").asString()).isEqualTo("GradeChanged");
        assertThat(body.get("schemaVersion").asInt()).isEqualTo(1);
        assertThat(body.get("aggregateId").asString()).isEqualTo(submission.getId().toString());
        assertThat(body.get("aggregateVersion").asInt()).isEqualTo(2);
        assertThat(Instant.parse(body.get("occurredAt").asString())).isEqualTo(event.getCreatedAt());
        assertThat(payload.get("gradeId").asString()).isEqualTo(saved.getId().toString());
        assertThat(payload.get("graderId").asString()).isEqualTo(saved.getGraderId().toString());
        assertThat(payload.get("submissionId").asString()).isEqualTo(submission.getId().toString());
        assertThat(payload.get("assignmentId").asString()).isEqualTo(assignment.getId().toString());
        assertThat(payload.get("courseId").asString()).isEqualTo(assignment.getCourseId().toString());
        assertThat(payload.get("studentId").asString()).isEqualTo(submission.getStudentId().toString());
        assertThat(payload.get("maxPoints").asInt()).isEqualTo(20);
        assertThat(payload.get("points").asInt()).isEqualTo(18);
        assertThat(payload.get("version").asInt()).isEqualTo(2);
        assertThat(payload.get("feedback").asString()).isEqualTo(saved.getFeedback());
        assertThat(Instant.parse(payload.get("gradedAt").asString())).isEqualTo(saved.getGradedAt());
        assertThat(event.getPublishedAt()).isNull();
        assertThat(event.getAttempts()).isZero();
        var order = inOrder(grades, outbox);
        order.verify(grades).save(input);
        order.verify(outbox).save(any());
    }

    @Test
    @DisplayName("Ошибка сохранения оценки не создаёт событие")
    void gradeSaveFailureDoesNotCreateOutboxEvent() {
        when(grades.save(saved)).thenThrow(new IllegalStateException("Database unavailable"));
        assertThatThrownBy(() -> actions.saveGradeAndPublishGradeChangeEvent(saved))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(outbox);
    }
}
