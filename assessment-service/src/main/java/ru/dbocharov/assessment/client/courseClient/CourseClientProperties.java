package ru.dbocharov.assessment.client.courseClient;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "clients.course")
public record CourseClientProperties(
        String url,
        Duration connectTimeout,
        Duration readTimeout
) {}
