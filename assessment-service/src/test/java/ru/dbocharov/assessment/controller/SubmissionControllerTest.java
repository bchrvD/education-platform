package ru.dbocharov.assessment.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.dbocharov.assessment.config.SecurityConfig;
import ru.dbocharov.assessment.dto.SubmissionPageResponse;
import ru.dbocharov.assessment.dto.SubmissionResponse;
import ru.dbocharov.assessment.exception.GlobalExceptionHandler;
import ru.dbocharov.assessment.security.CurrentUserProvider;
import ru.dbocharov.assessment.security.SecurityErrorHandler;
import ru.dbocharov.assessment.service.SubmissionService;
import ru.dbocharov.assessment.web.TraceIdFilter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static ru.dbocharov.assessment.support.SubmissionApiUrls.ASSIGNMENT_SUBMISSIONS_URL;
import static ru.dbocharov.assessment.support.SubmissionApiUrls.MY_SUBMISSION_URL;

@WebMvcTest(SubmissionController.class)
@Import({SecurityConfig.class, CurrentUserProvider.class, SecurityErrorHandler.class,
        GlobalExceptionHandler.class, TraceIdFilter.class})
class SubmissionControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean SubmissionService submissions;
    @MockitoBean JwtDecoder jwtDecoder;

    final UUID user = UUID.randomUUID();
    final UUID assignment = UUID.randomUUID();

    @Test
    @DisplayName("Чтение передаёт сервису пользователя из JWT и задание")
    void ownReadPassesJwtSubjectAndAssignmentToService() throws Exception {
        when(submissions.getSubmission(user, assignment)).thenReturn(response());
        mvc.perform(get(MY_SUBMISSION_URL, assignment)
                .with(jwt().jwt(token -> token.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentId").value(user.toString()))
                .andExpect(jsonPath("$.grade").value(nullValue()));
        verify(submissions).getSubmission(user, assignment);
    }

    @Test
    @DisplayName("Список передаёт сервису параметры пагинации")
    void teacherListPassesPageParameters() throws Exception {
        when(submissions.getListAssignmentSubmissions(user, assignment, 2, 5))
                .thenReturn(new SubmissionPageResponse(List.of(), 2, 5, 0L, 0));
        mvc.perform(get(ASSIGNMENT_SUBMISSIONS_URL, assignment).param("page", "2").param("size", "5")
                .with(jwt().jwt(token -> token.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_TEACHER"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page").value(2)).andExpect(jsonPath("$.size").value(5));
    }

    @Test
    @DisplayName("Сдача принимает ключ и ответ и возвращает 201")
    void postBindsHeaderAndReturns201() throws Exception {
        UUID key = UUID.randomUUID();
        when(submissions.submitAssignment(eq(user), eq(assignment), eq(key), any())).thenReturn(response());
        mvc.perform(post(ASSIGNMENT_SUBMISSIONS_URL, assignment).header("Idempotency-Key", key)
                .with(jwt().jwt(token -> token.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"Answer\"}"))
                .andExpect(status().isCreated());
        verify(submissions).submitAssignment(eq(user), eq(assignment), eq(key),
                argThat(body -> body.getAnswer().equals("Answer")));
    }

    @Test
    @DisplayName("Пустой ответ возвращает 400 до вызова сервиса")
    void blankAnswerReturns400BeforeService() throws Exception {
        mvc.perform(post(ASSIGNMENT_SUBMISSIONS_URL, assignment).header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"   \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(submissions);
    }

    @Test
    @DisplayName("Студент не имеет доступа к списку сдач")
    void studentCannotReadTeacherList() throws Exception {
        mvc.perform(get(ASSIGNMENT_SUBMISSIONS_URL, assignment)
                .with(jwt().jwt(token -> token.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(submissions);
    }

    @Test
    @DisplayName("Запрос без авторизации возвращает 401")
    void unauthenticatedRequestReturns401() throws Exception {
        mvc.perform(get(MY_SUBMISSION_URL, assignment))
                .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
        verifyNoInteractions(submissions);
    }

    @ParameterizedTest(name = "{displayName}: {0}={1}")
    @CsvSource({"page,-1", "size,101"})
    @DisplayName("Некорректная пагинация возвращает 400 до вызова сервиса")
    void invalidPaginationReturns400BeforeService(String parameter, String value) throws Exception {
        mvc.perform(get(ASSIGNMENT_SUBMISSIONS_URL, assignment).param(parameter, value)
                .with(jwt().jwt(token -> token.subject(user.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_TEACHER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NOT_VALID_REQUEST"));
        verifyNoInteractions(submissions);
    }

    private SubmissionResponse response() {
        return new SubmissionResponse(UUID.randomUUID(), assignment, user, "Answer", Instant.parse("2026-01-01T10:00:00Z"), null);
    }
}
