package ru.dbocharov.course.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.entity.Enrollment;
import ru.dbocharov.course.entity.OutboxEvent;
import ru.dbocharov.course.outbox.dto.EnrollmentCreated;
import ru.dbocharov.course.outbox.dto.EnrollmentCreatedPayload;
import ru.dbocharov.course.outbox.dto.EventType;
import ru.dbocharov.course.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EnrollmentOutboxWriter {
    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    private final static int SCHEMA_VERSION = 1;
    private final static int AGGREGATE_VERSION = 1;
    private final static String ENROLLMENT_TOPIC_NAME = "education.enrollment.v1";

    @Transactional
    public void saveEnrollmentCreated(Enrollment enrollment){
        UUID eventId = UUID.randomUUID();
        EnrollmentCreatedPayload payload = new EnrollmentCreatedPayload(
                enrollment.getId(),
                enrollment.getCourse().getId(),
                enrollment.getStudentId(),
                enrollment.getEnrolledAt()
        );

        EnrollmentCreated enrollmentCreated = new EnrollmentCreated(
                eventId,
                EventType.EnrollmentCreated,
                SCHEMA_VERSION,
                enrollment.getEnrolledAt(),
                enrollment.getId(),
                AGGREGATE_VERSION,
                payload
        );

        String json = jsonMapper.writeValueAsString(enrollmentCreated);

        outboxEventRepository.save(new OutboxEvent(
                eventId,
                ENROLLMENT_TOPIC_NAME,
                enrollment.getId().toString(),
                json,
                enrollment.getEnrolledAt()
        ));
    }
}
