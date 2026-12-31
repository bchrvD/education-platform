package ru.dbocharov.assessment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.controller.GradeController;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;
import ru.dbocharov.assessment.mapper.GradeMapper;
import ru.dbocharov.assessment.service.GradeActions;
import ru.dbocharov.assessment.service.GradeService;
import ru.dbocharov.assessment.service.SubmissionActions;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ru.dbocharov.assessment.support.GradeApiUrls.SUBMISSION_GRADE_URL;

@Import({GradeController.class, GradeService.class, GradeActions.class, SubmissionActions.class, GradeMapper.class})
class GradesApiIT extends BaseIT {
    UUID courseId;
    UUID assignmentId;
    UUID submissionId;
    UUID studentId;
    UUID teacherId;

    @BeforeEach
    void setUp() {
        courseId = UUID.randomUUID();
        assignmentId = UUID.randomUUID();
        submissionId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        teacherId = UUID.randomUUID();
        db.update("INSERT INTO assignments (id,course_id,title,instructions,max_points,deadline,status) VALUES (?,?,?,?,?,?,?)",
                assignmentId, courseId, "Java", "Explain List", 20,
                Timestamp.from(Instant.now().minusSeconds(3600)), "PUBLISHED");
        db.update("INSERT INTO submissions (id,assignment_id,student_id,answer,submitted_at) VALUES (?,?,?,?,?)",
                submissionId, assignmentId, studentId, "Answer", Timestamp.from(Instant.now().minusSeconds(7200)));
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(true, true, true, false));
    }

    @ParameterizedTest(name = "{displayName}: баллы {0}")
    @ValueSource(ints = {0, 20})
    @DisplayName("Первая оценка после дедлайна сохраняется с событием и статусом 201")
    void firstGradePersistsGradeAndEventAfterDeadline(int points) throws Exception {
        String response = mvc.perform(gradeRequest("{\"points\":" + points + ",\"expectedVersion\":0,\"feedback\":\"Good\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submissionId").value(submissionId.toString()))
                .andExpect(jsonPath("$.graderId").value(teacherId.toString()))
                .andExpect(jsonPath("$.points").value(points))
                .andExpect(jsonPath("$.version").value(1)).andReturn().getResponse().getContentAsString();
        UUID gradeId = UUID.fromString(json.readTree(response).get("gradeId").asString());
        assertThat(count("grades")).isEqualTo(1);
        assertThat(count("outbox_events")).isEqualTo(1);
        assertThat(db.queryForObject("SELECT points FROM grades WHERE id=?", Integer.class, gradeId)).isEqualTo(points);
        assertEventMatchesGrade(1);
        verify(course).getAccess(courseId, teacherId);
    }

    @Test
    @DisplayName("Исправление заменяет баллы и автора и создаёт событие новой версии")
    void updatePersistsNewStateAndReturns200() throws Exception {
        UUID gradeId = insertGrade();
        mvc.perform(gradeRequest("{\"points\":18,\"expectedVersion\":1,\"feedback\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeId").value(gradeId.toString()))
                .andExpect(jsonPath("$.points").value(18))
                .andExpect(jsonPath("$.feedback").value("Updated"))
                .andExpect(jsonPath("$.graderId").value(teacherId.toString()))
                .andExpect(jsonPath("$.version").value(2));
        assertThat(count("grades")).isEqualTo(1);
        assertThat(count("outbox_events")).isEqualTo(1);
        assertEventMatchesGrade(2);
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {"{\"points\":18,\"expectedVersion\":1}",
            "{\"points\":18,\"expectedVersion\":1,\"feedback\":null}"})
    @DisplayName("Отсутствующий или null-комментарий очищает прежний комментарий")
    void missingOrNullFeedbackClearsStoredComment(String body) throws Exception {
        insertGrade();
        mvc.perform(gradeRequest(body)).andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback").value(nullValue()));
        assertThat(db.queryForObject("SELECT feedback FROM grades", String.class)).isNull();
        assertEventMatchesGrade(2);
    }

    @Test
    @DisplayName("Повтор исправления со старой версией не меняет оценку и outbox")
    void repeatedUpdateWithOldVersionReturns409WithoutExtraEvent() throws Exception {
        insertGrade();
        String body = "{\"points\":18,\"expectedVersion\":1}";
        mvc.perform(gradeRequest(body)).andExpect(status().isOk());
        mvc.perform(gradeRequest(body)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_VALID_GRADE_VERSION"));
        assertThat(db.queryForObject("SELECT version FROM grades", Integer.class)).isEqualTo(2);
        assertThat(db.queryForObject("SELECT points FROM grades", Integer.class)).isEqualTo(18);
        assertThat(count("outbox_events")).isEqualTo(1);
    }

    @Test
    @DisplayName("Первая оценка с ненулевой версией возвращает 409 без записей")
    void firstGradeWithNonzeroVersionReturns409() throws Exception {
        mvc.perform(gradeRequest("{\"points\":10,\"expectedVersion\":3}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_VALID_GRADE_VERSION"));
        assertNoWrites();
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {"{\"points\":-1,\"expectedVersion\":0}",
            "{\"points\":21,\"expectedVersion\":0}", "{\"expectedVersion\":0}",
            "{\"points\":null,\"expectedVersion\":0}", "{\"points\":10}",
            "{\"points\":10,\"expectedVersion\":null}", "{\"points\":10,\"expectedVersion\":-1}"})
    @DisplayName("Невалидные баллы или версия возвращают 400 без записей")
    void invalidGradeRequestReturns400WithoutWrites(String body) throws Exception {
        mvc.perform(gradeRequest(body)).andExpect(status().isBadRequest());
        assertNoWrites();
    }

    @ParameterizedTest(name = "{displayName}: существует={0}, владелец={1}, опубликован={2}")
    @CsvSource({"false,false,false,404", "true,false,false,403", "true,false,true,403", "true,true,false,409"})
    @DisplayName("Отказ Course возвращает ошибку без сохранения оценки")
    void deniedCourseAccessDoesNotWrite(boolean exists, boolean owner, boolean published, int statusCode) throws Exception {
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(exists, published, owner, false));
        mvc.perform(gradeRequest("{\"points\":10,\"expectedVersion\":0}"))
                .andExpect(status().is(statusCode));
        assertNoWrites();
    }

    @Test
    @DisplayName("Недоступность Course возвращает 503 без записей")
    void courseOutageReturns503WithoutWrites() throws Exception {
        when(course.getAccess(courseId, teacherId)).thenThrow(new UnexpectedBehaviourExternalService("Unavailable"));
        mvc.perform(gradeRequest("{\"points\":10,\"expectedVersion\":0}"))
                .andExpect(status().isServiceUnavailable());
        assertNoWrites();
    }

    @Test
    @DisplayName("Неизвестная сдача возвращает 404 без обращения к Course")
    void missingSubmissionReturns404() throws Exception {
        mvc.perform(put(SUBMISSION_GRADE_URL, UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(teacherId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_TEACHER")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"points\":10,\"expectedVersion\":0}"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(course);
        assertNoWrites();
    }

    @ParameterizedTest(name = "{displayName}: роль {0}")
    @ValueSource(strings = {"STUDENT", "ADMIN"})
    @DisplayName("Оценивание недоступно пользователю без роли преподавателя")
    void wrongRoleReturns403WithoutWrites(String role) throws Exception {
        mvc.perform(put(SUBMISSION_GRADE_URL, submissionId)
                .with(jwt().jwt(token -> token.subject(studentId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                .contentType(MediaType.APPLICATION_JSON).content("{\"points\":10,\"expectedVersion\":0}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(course);
        assertNoWrites();
    }

    @Test
    @DisplayName("Оценивание без JWT возвращает 401")
    void missingJwtReturns401WithoutWrites() throws Exception {
        mvc.perform(put(SUBMISSION_GRADE_URL, submissionId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"points\":10,\"expectedVersion\":0}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(course);
        assertNoWrites();
    }

    @ParameterizedTest(name = "{displayName}: существующая оценка={0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("Ошибка записи outbox откатывает создание или изменение оценки")
    void outboxFailureRollsBackGrade(boolean existing) {
        UUID oldGrader = null;
        if (existing) {
            insertGrade();
            oldGrader = db.queryForObject("SELECT grader_id FROM grades", UUID.class);
        }
        db.execute("ALTER TABLE outbox_events ADD CONSTRAINT test_reject_grade_event CHECK (topic <> 'education.grade.v1')");
        try {
            int version = existing ? 1 : 0;
            assertThatThrownBy(() -> mvc.perform(gradeRequest("{\"points\":18,\"expectedVersion\":" + version + "}")))
                    .hasRootCauseInstanceOf(java.sql.SQLException.class);
            assertThat(count("outbox_events")).isZero();
            assertThat(count("grades")).isEqualTo(existing ? 1 : 0);
            if (existing) {
                assertThat(db.queryForObject("SELECT points FROM grades", Integer.class)).isEqualTo(15);
                assertThat(db.queryForObject("SELECT version FROM grades", Integer.class)).isEqualTo(1);
                assertThat(db.queryForObject("SELECT grader_id FROM grades", UUID.class)).isEqualTo(oldGrader);
                assertThat(db.queryForObject("SELECT feedback FROM grades", String.class)).isEqualTo("Old");
                Instant unchangedTime = db.queryForObject("SELECT graded_at FROM grades",
                        (rs, index) -> rs.getTimestamp(1).toInstant());
                assertThat(unchangedTime).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
            }
        } finally {
            db.execute("ALTER TABLE outbox_events DROP CONSTRAINT test_reject_grade_event");
        }
    }

    private MockHttpServletRequestBuilder gradeRequest(String body) {
        return put(SUBMISSION_GRADE_URL, submissionId)
                .with(jwt().jwt(token -> token.subject(teacherId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_TEACHER")))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private UUID insertGrade() {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO grades (id,submission_id,grader_id,points,feedback,version,graded_at) VALUES (?,?,?,?,?,?,?)",
                id, submissionId, UUID.randomUUID(), 15, "Old", 1, Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
        return id;
    }

    private void assertEventMatchesGrade(int version) {
        var grade = db.queryForMap("SELECT * FROM grades WHERE submission_id=?", submissionId);
        var row = db.queryForMap("SELECT * FROM outbox_events WHERE (payload->>'aggregateVersion')::int=?", version);
        var event = json.readTree(row.get("payload").toString());
        var payload = event.get("payload");
        assertThat(row.get("topic")).isEqualTo("education.grade.v1");
        assertThat(row.get("message_key")).isEqualTo(submissionId.toString());
        assertThat(row.get("published_at")).isNull();
        assertThat(row.get("attempts")).isEqualTo(0);
        assertThat(event.get("eventId").asString()).isEqualTo(row.get("event_id").toString());
        assertThat(event.get("type").asString()).isEqualTo("GradeChanged");
        assertThat(event.get("schemaVersion").asInt()).isEqualTo(1);
        assertThat(event.get("aggregateId").asString()).isEqualTo(submissionId.toString());
        assertThat(event.get("aggregateVersion").asInt()).isEqualTo(version);
        assertThat(payload.get("gradeId").asString()).isEqualTo(grade.get("id").toString());
        assertThat(payload.get("graderId").asString()).isEqualTo(teacherId.toString());
        assertThat(grade.get("grader_id")).isEqualTo(teacherId);
        assertThat(payload.get("submissionId").asString()).isEqualTo(submissionId.toString());
        assertThat(payload.get("assignmentId").asString()).isEqualTo(assignmentId.toString());
        assertThat(payload.get("courseId").asString()).isEqualTo(courseId.toString());
        assertThat(payload.get("studentId").asString()).isEqualTo(studentId.toString());
        assertThat(payload.get("maxPoints").asInt()).isEqualTo(20);
        assertThat(payload.get("points").asInt()).isEqualTo(grade.get("points"));
        assertThat(payload.get("version").asInt()).isEqualTo(grade.get("version"));
        assertThat(payload.get("feedback").isNull() ? null : payload.get("feedback").asString())
                .isEqualTo(grade.get("feedback"));
        // PostgreSQL stores microseconds, while the event retains the original Instant precision.
        Instant storedTime = db.queryForObject("SELECT graded_at FROM grades WHERE submission_id=?",
                (rs, index) -> rs.getTimestamp(1).toInstant(), submissionId);
        assertThat(Instant.parse(payload.get("gradedAt").asString())).isCloseTo(storedTime, within(1, ChronoUnit.MICROS));
    }

    private long count(String table) {
        return db.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    private void assertNoWrites() {
        assertThat(count("grades")).isZero();
        assertThat(count("outbox_events")).isZero();
    }
}
