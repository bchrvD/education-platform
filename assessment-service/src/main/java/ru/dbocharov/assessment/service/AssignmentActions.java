package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.dto.AssignmentPublished;
import ru.dbocharov.assessment.dto.AssignmentPublishedPayload;
import ru.dbocharov.assessment.dto.EventType;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.exception.NoSuchAssignmentException;
import ru.dbocharov.assessment.repository.AssignmentRepository;
import ru.dbocharov.assessment.repository.OutboxEventRepository;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentActions {
    private final static String ASSIGNMENT_PUBLISHED_KAFKA_TOPIC_NAME = "education.assignment.v1";

    private final AssignmentRepository assignmentRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public Assignment save(Assignment assignment) {
        return assignmentRepository.save(assignment);
    }

    public Page<Assignment> getPublishAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentRepository.findAssignmentsByCourseIdAndStatus(courseId, AssignmentStatus.PUBLISHED, pageable);
    }

    public Page<Assignment> getPublishAndDraftAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentRepository.findAssignmentsByCourseId(courseId, pageable);
    }

    public UUID getCourseIdByAssignmentId(UUID assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElseThrow(() ->
                new NoSuchAssignmentException("assignment %s does not exist".formatted(assignmentId)));
        return assignment.getCourseId();
    }

    @Transactional
    public Assignment publishAssignment(UUID assignmentId) {
        Assignment assignment = assignmentRepository.findForUpdateById(assignmentId).orElseThrow(() ->
                new NoSuchAssignmentException("assignment %s does not exist".formatted(assignmentId)));
        if (assignment.getStatus().equals(AssignmentStatus.PUBLISHED)) return assignment;

        assignment.setStatus(AssignmentStatus.PUBLISHED);
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        AssignmentPublishedPayload payload = new AssignmentPublishedPayload(assignmentId, assignment.getCourseId(), assignment.getMaxPoints());
        AssignmentPublished assignmentPublished = new AssignmentPublished(
                eventId,
                EventType.AssignmentPublished,
                1,
                now,
                assignmentId,
                1,
                payload
        );
        outboxEventRepository.save(new OutboxEvent(
                eventId,
                ASSIGNMENT_PUBLISHED_KAFKA_TOPIC_NAME,
                assignmentId.toString(),
                objectMapper.writeValueAsString(assignmentPublished),
                now
        ));
        return assignmentRepository.save(assignment);
    }

    public Assignment findById(UUID assignmentId) {
        return assignmentRepository.findById(assignmentId).orElseThrow(()-> new NoSuchAssignmentException("Assignment %s does not exist".formatted(assignmentId)));
    }
}
