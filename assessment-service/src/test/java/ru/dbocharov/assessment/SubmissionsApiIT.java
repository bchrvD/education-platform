package ru.dbocharov.assessment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.controller.SubmissionController;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;
import ru.dbocharov.assessment.mapper.GradeMapper;
import ru.dbocharov.assessment.mapper.SubmissionMapper;
import ru.dbocharov.assessment.mapper.SubmissionPage2SubmissionPageResponseMapper;
import ru.dbocharov.assessment.service.AssignmentActions;
import ru.dbocharov.assessment.service.GradeActions;
import ru.dbocharov.assessment.service.SubmissionActions;
import ru.dbocharov.assessment.service.SubmissionService;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static ru.dbocharov.assessment.support.SubmissionApiUrls.ASSIGNMENT_SUBMISSIONS_URL;
import static ru.dbocharov.assessment.support.SubmissionApiUrls.MY_SUBMISSION_URL;

@Import({SubmissionController.class, SubmissionService.class, SubmissionActions.class,
        AssignmentActions.class, GradeActions.class, SubmissionMapper.class, GradeMapper.class,
        SubmissionPage2SubmissionPageResponseMapper.class})
class SubmissionsApiIT extends BaseIT {
    UUID courseId;
    UUID assignmentId;
    UUID studentId;
    UUID teacherId;
    Instant deadline;

    @BeforeEach
    void setUp() {
        courseId = UUID.randomUUID();
        assignmentId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        teacherId = UUID.randomUUID();
        deadline = Instant.now().plusSeconds(3600);
        insertAssignment(assignmentId, courseId, "PUBLISHED", deadline);
        when(course.getAccess(eq(courseId), any(UUID.class))).thenAnswer(invocation -> {
            UUID user = invocation.getArgument(1);
            return new CourseAccessResponse(true, true, teacherId.equals(user), studentId.equals(user));
        });
    }

    @Test
    @DisplayName("Студент видит свою сдачу с нулевой оценкой")
    void studentGetsOnlyOwnSubmissionWithZeroPointGrade() throws Exception {
        UUID own = insertSubmission(assignmentId, studentId, "Own", Instant.now());
        insertSubmission(assignmentId, UUID.randomUUID(), "Private answer", Instant.now());
        insertGrade(own, 0);
        mvc.perform(ownGet()).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(own.toString()))
                .andExpect(jsonPath("$.studentId").value(studentId.toString()))
                .andExpect(jsonPath("$.answer").value("Own"))
                .andExpect(jsonPath("$.grade.points").value(0))
                .andExpect(jsonPath("$.grade.version").value(1));
    }

    @Test
    @DisplayName("У непроверенной сдачи оценка равна null")
    void ungradedSubmissionHasExplicitNullGrade() throws Exception {
        insertSubmission(assignmentId, studentId, "Answer", Instant.now());
        mvc.perform(ownGet()).andExpect(status().isOk()).andExpect(jsonPath("$.grade").value(nullValue()));
    }

    @Test
    @DisplayName("Чужая сдача не заменяет отсутствующую свою")
    void missingOwnSubmissionIs404EvenWhenAnotherStudentHasSubmitted() throws Exception {
        insertSubmission(assignmentId, UUID.randomUUID(), "Other", Instant.now());
        mvc.perform(ownGet()).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Отсутствующее задание возвращает 404")
    void missingAssignmentIs404() throws Exception {
        mvc.perform(get(MY_SUBMISSION_URL, UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(studentId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Сдача черновика недоступна студенту")
    void ownReadOfDraftIs403() throws Exception {
        db.update("UPDATE assignments SET status='DRAFT' WHERE id=?", assignmentId);
        mvc.perform(ownGet()).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Список содержит оценки и сохраняет порядок страниц")
    void teacherListFiltersAssignmentAndIncludesGradesWithStablePagination() throws Exception {
        Instant sameTime = Instant.parse("2026-01-01T10:00:00Z");
        UUID first = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID third = UUID.fromString("00000000-0000-0000-0000-000000000003");
        insertSubmission(first, assignmentId, UUID.randomUUID(), "First", sameTime);
        insertSubmission(second, assignmentId, UUID.randomUUID(), "Second", sameTime);
        insertSubmission(third, assignmentId, UUID.randomUUID(), "Third", sameTime);
        insertGrade(third, 15);
        UUID otherAssignment = UUID.randomUUID();
        insertAssignment(otherAssignment, UUID.randomUUID(), "PUBLISHED", deadline);
        insertSubmission(otherAssignment, UUID.randomUUID(), "Other assignment", sameTime.plusSeconds(10));

        mvc.perform(teacherList().param("size", "2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(third.toString()))
                .andExpect(jsonPath("$.items[0].grade.points").value(15))
                .andExpect(jsonPath("$.items[1].id").value(second.toString()))
                .andExpect(jsonPath("$.items[1].grade").value(nullValue()))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(teacherList().param("size", "2").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(first.toString()));
        mvc.perform(teacherList().param("page", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    @DisplayName("Владелец видит пустой список сдач черновика")
    void ownerCanListDraftWithNoSubmissions() throws Exception {
        db.update("UPDATE assignments SET status='DRAFT' WHERE id=?", assignmentId);
        mvc.perform(teacherList()).andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("Чужой преподаватель не видит сдачи")
    void anotherTeacherCannotListSubmissions() throws Exception {
        mvc.perform(get(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_TEACHER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Сдача и ключ идемпотентности сохраняются вместе")
    void newSubmissionPersistsSubmissionAndIdempotencyTogether() throws Exception {
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);
        MvcResult result = mvc.perform(studentPost(UUID.randomUUID(), "Answer\nsecond line"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(studentId.toString()))
                .andExpect(jsonPath("$.assignmentId").value(assignmentId.toString()))
                .andExpect(jsonPath("$.grade").value(nullValue())).andReturn();
        var body = json.readTree(result.getResponse().getContentAsString());
        assertThat(Instant.parse(body.get("submittedAt").asString())).isBetween(before, Instant.now());
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
        assertThat(db.queryForObject("SELECT submission_id FROM idempotencies", UUID.class))
                .isEqualTo(UUID.fromString(body.get("id").asString()));
        assertThat(count("outbox_events")).isZero();
    }

    @Test
    @DisplayName("Повтор после дедлайна и оценки возвращает прежний ответ")
    void replayAfterDeadlineAndGradingReturnsOriginalResponse() throws Exception {
        UUID key = UUID.randomUUID();
        String original = mvc.perform(studentPost(key, "Original")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID submissionId = UUID.fromString(json.readTree(original).get("id").asString());
        insertGrade(submissionId, 18);
        db.update("UPDATE assignments SET deadline=? WHERE id=?", Timestamp.from(Instant.now().minusSeconds(60)), assignmentId);
        String replay = mvc.perform(studentPost(key, "Original")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.grade").value(nullValue())).andReturn().getResponse().getContentAsString();
        assertThat(replay).isEqualTo(original);
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
        verify(course, times(2)).getAccess(courseId, studentId);
    }

    @Test
    @DisplayName("Изменённый ответ с прежним ключом возвращает 409")
    void changedPayloadForSameKeyIs409() throws Exception {
        UUID key = UUID.randomUUID();
        mvc.perform(studentPost(key, "Answer")).andExpect(status().isCreated());
        mvc.perform(studentPost(key, "Answer ")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_CONFLICT"));
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
    }

    @Test
    @DisplayName("Повторная сдача с новым ключом возвращает 409")
    void anotherKeyForSameAssignmentIs409() throws Exception {
        mvc.perform(studentPost(UUID.randomUUID(), "Answer")).andExpect(status().isCreated());
        mvc.perform(studentPost(UUID.randomUUID(), "Answer")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SUBMISSION_ALREADY_EXISTS"));
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
    }

    @Test
    @DisplayName("Сдача после дедлайна отклоняется без записи")
    void newSubmissionAfterDeadlineIs409WithoutWrites() throws Exception {
        db.update("UPDATE assignments SET deadline=? WHERE id=?", Timestamp.from(Instant.now().minusSeconds(60)), assignmentId);
        mvc.perform(studentPost(UUID.randomUUID(), "Answer")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DEADLINE_EXPIRED"));
        assertNoSubmissionWrites();
    }

    @Test
    @DisplayName("Сдача черновика отклоняется без записи")
    void draftSubmissionIs409WithoutWrites() throws Exception {
        db.update("UPDATE assignments SET status='DRAFT' WHERE id=?", assignmentId);
        mvc.perform(studentPost(UUID.randomUUID(), "Answer")).andExpect(status().isConflict());
        assertNoSubmissionWrites();
    }

    @Test
    @DisplayName("Студент без записи на курс не читает и не сдаёт")
    void unenrolledStudentCannotReadOrSubmit() throws Exception {
        when(course.getAccess(courseId, studentId)).thenReturn(new CourseAccessResponse(true, true, false, false));
        mvc.perform(ownGet()).andExpect(status().isForbidden());
        mvc.perform(studentPost(UUID.randomUUID(), "Answer")).andExpect(status().isForbidden());
        assertNoSubmissionWrites();
    }

    @Test
    @DisplayName("Недоступность Course возвращает 503 во всех методах")
    void courseOutageIs503ForAllThreeEndpoints() throws Exception {
        when(course.getAccess(eq(courseId), any(UUID.class))).thenThrow(new UnexpectedBehaviourExternalService("Course unavailable"));
        for (var request : List.of(ownGet(), teacherList(), studentPost(UUID.randomUUID(), "Answer"))) {
            mvc.perform(request).andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value("UNEXPECTED_EXTERNAL_RESPONSE"));
        }
        assertNoSubmissionWrites();
    }

    @ParameterizedTest(name = "{displayName}: {0}, {1}, {2}")
    @CsvSource({"GET,me/submission,TEACHER", "GET,me/submission,ADMIN", "GET,submissions,STUDENT",
            "GET,submissions,ADMIN", "POST,submissions,TEACHER", "POST,submissions,ADMIN"})
    @DisplayName("Неподходящая роль возвращает 403")
    void wrongRoleIs403(String method, String resource, String role) throws Exception {
        String url = resource.equals("me/submission") ? MY_SUBMISSION_URL : ASSIGNMENT_SUBMISSIONS_URL;
        var request = method.equals("POST") ? post(url, assignmentId)
                .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"A\"}")
                : get(url, assignmentId);
        mvc.perform(request.with(jwt().jwt(token -> token.subject(studentId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)))).andExpect(status().isForbidden());
        verifyNoInteractions(course);
    }

    @Test
    @DisplayName("Запросы без JWT возвращают 401 с traceId")
    void missingJwtIs401ForAllThreeEndpointsWithTraceId() throws Exception {
        var requests = List.of(get(MY_SUBMISSION_URL, assignmentId),
                get(ASSIGNMENT_SUBMISSIONS_URL, assignmentId),
                post(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"A\"}"));
        for (var request : requests) {
            var response = mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", "Bearer")).andReturn().getResponse();
            String trace = json.readTree(response.getContentAsString()).get("traceId").asString();
            assertThat(response.getHeader("X-Trace-Id")).isEqualTo(trace);
            assertThatCode(() -> UUID.fromString(trace)).doesNotThrowAnyException();
        }
        verifyNoInteractions(course);
    }

    @Test
    @DisplayName("Некорректная сдача возвращает 400 без записи")
    void invalidSubmissionRequestsAre400WithoutWrites() throws Exception {
        mvc.perform(studentPost(UUID.randomUUID(), " \n\t")).andExpect(status().isBadRequest());
        mvc.perform(studentPost(UUID.randomUUID(), "x".repeat(100001))).andExpect(status().isBadRequest());
        mvc.perform(post(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(studentId.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"A\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(studentId.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .header("Idempotency-Key", "invalid").contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"A\"}"))
                .andExpect(status().isBadRequest());
        assertNoSubmissionWrites();
    }

    @Test
    @DisplayName("Некорректная пагинация возвращает 400")
    void paginationOutsideContractIs400() throws Exception {
        mvc.perform(teacherList().param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(teacherList().param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Параллельные повторы создают одну сдачу")
    void concurrentSameKeyCreatesOneSubmissionAndBothRequestsSucceed() throws Exception {
        UUID key = UUID.randomUUID();
        List<MvcResult> results = concurrentSubmit(key, key);
        assertThat(results).allSatisfy(result -> assertThat(result.getResponse().getStatus()).isEqualTo(201));
        assertThat(results.getFirst().getResponse().getContentAsString())
                .isEqualTo(results.get(1).getResponse().getContentAsString());
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
    }

    @Test
    @DisplayName("Параллельные разные ключи дают сдачу и конфликт")
    void concurrentDifferentKeysCreateOneSubmissionAndOneConflict() throws Exception {
        var results = concurrentSubmit(UUID.randomUUID(), UUID.randomUUID());
        assertThat(results.stream().map(result -> result.getResponse().getStatus()).toList())
                .containsExactlyInAnyOrder(201, 409);
        assertThat(count("submissions")).isEqualTo(1);
        assertThat(count("idempotencies")).isEqualTo(1);
    }

    @Test
    @DisplayName("Ошибка записи ключа откатывает сохранение сдачи")
    void failureToStoreIdempotencyRollsBackSubmissionInsert() throws Exception {
        // A temporary test-only constraint fails the second write, after Submission.save().
        db.execute("ALTER TABLE idempotencies ADD CONSTRAINT test_reject_status CHECK (response_status <> 201)");
        try {
            assertThatThrownBy(() -> mvc.perform(studentPost(UUID.randomUUID(), "Answer")))
                    .hasRootCauseInstanceOf(java.sql.SQLException.class);
            assertNoSubmissionWrites();
        } finally {
            db.execute("ALTER TABLE idempotencies DROP CONSTRAINT test_reject_status");
        }
    }

    private List<MvcResult> concurrentSubmit(UUID firstKey, UUID secondKey) throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { start.await(); return mvc.perform(studentPost(firstKey, "Same answer")).andReturn(); });
            var second = pool.submit(() -> { start.await(); return mvc.perform(studentPost(secondKey, "Same answer")).andReturn(); });
            start.countDown();
            return List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
        }
    }

    private MockHttpServletRequestBuilder ownGet() {
        return get(MY_SUBMISSION_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(studentId.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")));
    }

    private MockHttpServletRequestBuilder teacherList() {
        return get(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(teacherId.toString())).authorities(new SimpleGrantedAuthority("ROLE_TEACHER")));
    }

    private MockHttpServletRequestBuilder studentPost(UUID key, String answer) {
        return post(ASSIGNMENT_SUBMISSIONS_URL, assignmentId)
                .with(jwt().jwt(token -> token.subject(studentId.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("answer", answer)));
    }

    private void insertAssignment(UUID id, UUID course, String status, Instant deadline) {
        db.update("INSERT INTO assignments (id,course_id,title,instructions,max_points,deadline,status) VALUES (?,?,?,?,?,?,?)",
                id, course, "Java", "Explain List", 20, Timestamp.from(deadline), status);
    }

    private UUID insertSubmission(UUID assignment, UUID student, String answer, Instant time) {
        UUID id = UUID.randomUUID();
        insertSubmission(id, assignment, student, answer, time);
        return id;
    }

    private void insertSubmission(UUID id, UUID assignment, UUID student, String answer, Instant time) {
        db.update("INSERT INTO submissions (id,assignment_id,student_id,answer,submitted_at) VALUES (?,?,?,?,?)",
                id, assignment, student, answer, Timestamp.from(time));
    }

    private void insertGrade(UUID submission, int points) {
        db.update("INSERT INTO grades (id,submission_id,grader_id,points,feedback,version,graded_at) VALUES (?,?,?,?,?,?,?)",
                UUID.randomUUID(), submission, teacherId, points, "Feedback", 1, Timestamp.from(Instant.now()));
    }

    private long count(String table) {
        return db.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    private void assertNoSubmissionWrites() {
        assertThat(count("submissions")).isZero();
        assertThat(count("idempotencies")).isZero();
    }
}
