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
import ru.dbocharov.assessment.controller.AssignmentController;
import ru.dbocharov.assessment.dto.CreateAssignmentRequest;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;
import ru.dbocharov.assessment.mapper.AssignmentMapper;
import ru.dbocharov.assessment.mapper.AssignmentPage2AssignmentPageResponseMapper;
import ru.dbocharov.assessment.service.AssignmentActions;
import ru.dbocharov.assessment.service.AssignmentService;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ru.dbocharov.assessment.support.AssignmentApiUrls.COURSE_ASSIGNMENTS_URL;
import static ru.dbocharov.assessment.support.AssignmentApiUrls.PUBLISH_ASSIGNMENT_URL;

@Import({AssignmentController.class, AssignmentService.class, AssignmentActions.class,
        AssignmentMapper.class, AssignmentPage2AssignmentPageResponseMapper.class})
class AssignmentsApiIT extends BaseIT {
    UUID courseId;
    UUID teacherId;
    UUID studentId;
    UUID assignmentId;
    Instant deadline;

    @BeforeEach
    void setUp() {
        courseId = UUID.randomUUID();
        teacherId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        assignmentId = UUID.randomUUID();
        deadline = Instant.parse("2027-02-01T10:00:00Z");
        when(course.getAccess(eq(courseId), any(UUID.class))).thenAnswer(call -> {
            UUID user = call.getArgument(1);
            return new CourseAccessResponse(true, true, teacherId.equals(user), studentId.equals(user));
        });
    }

    @Test
    @DisplayName("Создание сохраняет черновик с courseId из пути без события")
    void createPersistsDraftInUnpublishedCourseWithoutEvent() throws Exception {
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(true, false, true, false));
        var result = mvc.perform(createRequest()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").value(courseId.toString()))
                .andExpect(jsonPath("$.title").value("Java"))
                .andExpect(jsonPath("$.instructions").value("Explain List"))
                .andExpect(jsonPath("$.maxPoints").value(20))
                .andExpect(jsonPath("$.status").value("DRAFT")).andReturn();
        UUID id = UUID.fromString(json.readTree(result.getResponse().getContentAsString()).get("id").asString());
        var stored = db.queryForMap("SELECT * FROM assignments WHERE id=?", id);
        assertThat(stored.get("course_id")).isEqualTo(courseId);
        assertThat(stored.get("status")).isEqualTo("DRAFT");
        assertThat(count("outbox_events")).isZero();
    }

    @Test
    @DisplayName("Владелец видит оба статуса с сортировкой и пагинацией")
    void ownerListsDraftAndPublishedWithStablePagination() throws Exception {
        UUID first = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000002");
        insertAssignment(first, courseId, "DRAFT");
        insertAssignment(second, courseId, "PUBLISHED");
        insertAssignment(UUID.randomUUID(), UUID.randomUUID(), "PUBLISHED");
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(true, false, true, false));
        mvc.perform(teacher(get(COURSE_ASSIGNMENTS_URL, courseId)).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(first.toString()))
                .andExpect(jsonPath("$.items[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(teacher(get(COURSE_ASSIGNMENTS_URL, courseId)).param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(second.toString()));
        mvc.perform(teacher(get(COURSE_ASSIGNMENTS_URL, courseId)).param("page", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    @DisplayName("Студент видит только опубликованные задания своего курса")
    void studentListsOnlyPublishedAssignmentsOfRequestedCourse() throws Exception {
        insertAssignment(assignmentId, courseId, "PUBLISHED");
        insertAssignment(UUID.randomUUID(), courseId, "DRAFT");
        insertAssignment(UUID.randomUUID(), UUID.randomUUID(), "PUBLISHED");
        mvc.perform(get(COURSE_ASSIGNMENTS_URL, courseId).with(jwt().jwt(token -> token.subject(studentId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(assignmentId.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @ParameterizedTest(name = "{displayName}: опубликован={0}, запись={1}")
    @CsvSource({"false,true", "true,false", "false,false"})
    @DisplayName("Студенту закрыт список без публикации курса или записи")
    void studentWithoutCourseAccessCannotListAssignments(boolean published, boolean enrolled) throws Exception {
        when(course.getAccess(courseId, studentId)).thenReturn(new CourseAccessResponse(true, published, false, enrolled));
        mvc.perform(get(COURSE_ASSIGNMENTS_URL, courseId).with(jwt().jwt(token -> token.subject(studentId.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Публикация атомарно сохраняет статус и полное событие")
    void publicationPersistsStatusAndCompleteOutboxEvent() throws Exception {
        insertAssignment(assignmentId, courseId, "DRAFT");
        mvc.perform(publishRequest()).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(assignmentId.toString()))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        assertThat(db.queryForObject("SELECT status FROM assignments WHERE id=?", String.class, assignmentId)).isEqualTo("PUBLISHED");
        var stored = db.queryForMap("SELECT * FROM outbox_events");
        var event = json.readTree(stored.get("payload").toString());
        assertThat(stored.get("topic")).isEqualTo("education.assignment.v1");
        assertThat(stored.get("message_key")).isEqualTo(assignmentId.toString());
        assertThat(stored.get("published_at")).isNull();
        assertThat(event.get("eventId").asString()).isEqualTo(stored.get("event_id").toString());
        assertThat(event.get("type").asString()).isEqualTo("AssignmentPublished");
        assertThat(event.get("schemaVersion").asInt()).isEqualTo(1);
        assertThat(event.get("aggregateId").asString()).isEqualTo(assignmentId.toString());
        assertThat(event.get("aggregateVersion").asInt()).isEqualTo(1);
        assertThat(event.get("payload").get("assignmentId").asString()).isEqualTo(assignmentId.toString());
        assertThat(event.get("payload").get("courseId").asString()).isEqualTo(courseId.toString());
        assertThat(event.get("payload").get("maxPoints").asInt()).isEqualTo(20);
    }

    @Test
    @DisplayName("Повтор публикации возвращает прежний ответ без второго события")
    void repeatedPublicationDoesNotCreateSecondEvent() throws Exception {
        insertAssignment(assignmentId, courseId, "DRAFT");
        String first = mvc.perform(publishRequest()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(publishRequest()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);
        assertThat(count("outbox_events")).isEqualTo(1);
        verify(course, times(2)).getAccess(courseId, teacherId);
    }

    @ParameterizedTest(name = "{displayName}: существует={0}, владелец={1}, опубликован={2}")
    @CsvSource({"false,false,false,404", "true,false,false,403", "true,false,true,403", "true,true,false,409"})
    @DisplayName("Отказ Course оставляет задание черновиком без события")
    void deniedCourseAccessPreventsPublication(boolean exists, boolean owner, boolean published, int code) throws Exception {
        insertAssignment(assignmentId, courseId, "DRAFT");
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(exists, published, owner, false));
        mvc.perform(publishRequest()).andExpect(status().is(code));
        assertThat(db.queryForObject("SELECT status FROM assignments WHERE id=?", String.class, assignmentId)).isEqualTo("DRAFT");
        assertThat(count("outbox_events")).isZero();
    }

    @Test
    @DisplayName("Неизвестное задание возвращает 404 без вызова Course")
    void missingAssignmentReturns404BeforeCourseCall() throws Exception {
        mvc.perform(publishRequest()).andExpect(status().isNotFound());
        verifyNoInteractions(course);
        assertThat(count("outbox_events")).isZero();
    }

    @ParameterizedTest(name = "{displayName}: существует={0}")
    @CsvSource({"false,false,404", "true,false,403"})
    @DisplayName("Создание недоступно без курса или владения")
    void creationRequiresExistingCourseAndOwner(boolean exists, boolean owner, int code) throws Exception {
        when(course.getAccess(courseId, teacherId)).thenReturn(new CourseAccessResponse(exists, true, owner, false));
        mvc.perform(createRequest()).andExpect(status().is(code));
        assertThat(count("assignments")).isZero();
        assertThat(count("outbox_events")).isZero();
    }

    @Test
    @DisplayName("Ошибка записи события откатывает публикацию задания")
    void outboxFailureRollsBackAssignmentStatus() {
        insertAssignment(assignmentId, courseId, "DRAFT");
        db.execute("ALTER TABLE outbox_events ADD CONSTRAINT test_reject_assignment_event CHECK (topic <> 'education.assignment.v1')");
        try {
            assertThatThrownBy(() -> mvc.perform(publishRequest())).hasRootCauseInstanceOf(java.sql.SQLException.class);
            assertThat(db.queryForObject("SELECT status FROM assignments WHERE id=?", String.class, assignmentId)).isEqualTo("DRAFT");
            assertThat(count("outbox_events")).isZero();
        } finally {
            db.execute("ALTER TABLE outbox_events DROP CONSTRAINT test_reject_assignment_event");
        }
    }

    @ParameterizedTest(name = "{displayName}: поле {0}")
    @ValueSource(strings = {"title", "instructions", "maxPoints", "deadline"})
    @DisplayName("Невалидное поле задания возвращает 400 без сохранения")
    void invalidAssignmentFieldDoesNotCreateDraft(String field) throws Exception {
        var body = json.createObjectNode().put("title", "Java").put("instructions", "Explain List")
                .put("maxPoints", 20).put("deadline", deadline.toString());
        if (field.equals("maxPoints")) body.put(field, 0);
        else body.put(field, " ");
        mvc.perform(teacher(post(COURSE_ASSIGNMENTS_URL, courseId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        assertThat(count("assignments")).isZero();
        assertThat(count("outbox_events")).isZero();
    }

    @ParameterizedTest(name = "{displayName}: {0}={1}")
    @CsvSource({"page,-1", "size,0", "size,101"})
    @DisplayName("Некорректная пагинация списка возвращает 400")
    void invalidPaginationReturns400(String parameter, String value) throws Exception {
        mvc.perform(teacher(get(COURSE_ASSIGNMENTS_URL, courseId)).param(parameter, value))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(course);
    }

    @Test
    @DisplayName("Недоступность Course возвращает 503 во всех операциях заданий")
    void courseOutageReturns503ForAllOperations() throws Exception {
        insertAssignment(assignmentId, courseId, "DRAFT");
        when(course.getAccess(courseId, teacherId)).thenThrow(new UnexpectedBehaviourExternalService("Unavailable"));
        for (var request : List.of(createRequest(), teacher(get(COURSE_ASSIGNMENTS_URL, courseId)), publishRequest())) {
            mvc.perform(request).andExpect(status().isServiceUnavailable());
        }
        assertThat(count("assignments")).isEqualTo(1);
        assertThat(count("outbox_events")).isZero();
    }

    @ParameterizedTest(name = "{displayName}: роль {0}")
    @ValueSource(strings = {"STUDENT", "ADMIN"})
    @DisplayName("Создание и публикация доступны только преподавателю")
    void wrongRoleCannotCreateOrPublish(String role) throws Exception {
        for (var request : List.of(post(COURSE_ASSIGNMENTS_URL, courseId), post(PUBLISH_ASSIGNMENT_URL, assignmentId))) {
            mvc.perform(request.with(jwt().jwt(token -> token.subject(studentId.toString()))
                            .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                    .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(validRequest())))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(course);
        assertThat(count("assignments")).isZero();
    }

    @Test
    @DisplayName("Запросы заданий без JWT возвращают 401")
    void missingJwtReturns401ForAllAssignmentOperations() throws Exception {
        for (var request : List.of(post(COURSE_ASSIGNMENTS_URL, courseId), get(COURSE_ASSIGNMENTS_URL, courseId),
                post(PUBLISH_ASSIGNMENT_URL, assignmentId))) {
            mvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(course);
    }

    private MockHttpServletRequestBuilder teacher(MockHttpServletRequestBuilder request) {
        return request.with(jwt().jwt(token -> token.subject(teacherId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_TEACHER")));
    }

    private MockHttpServletRequestBuilder createRequest() {
        return teacher(post(COURSE_ASSIGNMENTS_URL, courseId)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(validRequest()));
    }

    private MockHttpServletRequestBuilder publishRequest() {
        return teacher(post(PUBLISH_ASSIGNMENT_URL, assignmentId));
    }

    private CreateAssignmentRequest validRequest() {
        return new CreateAssignmentRequest("Java", "Explain List", 20, deadline);
    }

    private void insertAssignment(UUID id, UUID courseId, String status) {
        db.update("INSERT INTO assignments (id,course_id,title,instructions,max_points,deadline,status) VALUES (?,?,?,?,?,?,?)",
                id, courseId, "Java", "Explain List", 20, Timestamp.from(deadline), status);
    }

    private long count(String table) {
        return db.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }
}
