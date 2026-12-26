package ru.dbocharov.assessment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.config.SecurityConfig;
import ru.dbocharov.assessment.exception.GlobalExceptionHandler;
import ru.dbocharov.assessment.security.CurrentUserProvider;
import ru.dbocharov.assessment.security.SecurityErrorHandler;
import ru.dbocharov.assessment.web.TraceIdFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared MVC, Security, Flyway and PostgreSQL infrastructure.
 * Subclasses import the controllers and services under test.
 * Requests use their own transactions; test data is cleared before each test.
 */
@Tag("it")
@SpringBootTest(classes = BaseIT.Application.class, properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
public abstract class BaseIT {
    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate db;
    @Autowired protected JsonMapper json;
    @MockitoBean protected CourseClient course;
    @MockitoBean protected JwtDecoder jwtDecoder;

    @BeforeEach
    protected void cleanDatabase() {
        db.execute("TRUNCATE TABLE idempotencies, grades, submissions, assignments, outbox_events CASCADE");
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @EntityScan("ru.dbocharov.assessment.entity")
    @EnableJpaRepositories("ru.dbocharov.assessment.repository")
    @Import({SecurityConfig.class, CurrentUserProvider.class, SecurityErrorHandler.class,
            GlobalExceptionHandler.class, TraceIdFilter.class})
    static class Application {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }
}
