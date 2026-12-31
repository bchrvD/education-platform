package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.dto.EventType;
import ru.dbocharov.assessment.dto.GradeChangePayload;
import ru.dbocharov.assessment.dto.GradeChanged;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.repository.GradeRepository;
import ru.dbocharov.assessment.repository.OutboxEventRepository;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeActions {
    private final String KAFKA_TOPIC_NAME = "education.grade.v1";

    private final GradeRepository gradeRepository;
    private final OutboxEventRepository outboxEventRepository;
    private  final ObjectMapper objectMapper;

    Grade findGradeBySubmissionId(UUID submissionId){
        return gradeRepository.findBySubmissionId(submissionId).orElse(null);
    }

    Map<UUID, Grade> findGradesGropedBySubmissionIds(Collection<UUID> submissionIds){
        return gradeRepository.findBySubmissionIdIn(submissionIds)
                .stream().collect(Collectors.toMap(
                        grade -> grade.getSubmission().getId(),
                        grade -> grade
                ));
    }

    @Transactional
    public Grade saveGradeAndPublishGradeChangeEvent(Grade grade) {
        Grade savedGrade = gradeRepository.save(grade);

        Instant now = Instant.now();
        Submission submission = savedGrade.getSubmission();
        Assignment assignment = submission.getAssignment();
        GradeChangePayload gradeChangePayload = new GradeChangePayload(
                savedGrade.getId(),
                savedGrade.getGraderId(),
                submission.getId(),
                assignment.getId(),
                assignment.getCourseId(),
                submission.getStudentId(),
                assignment.getMaxPoints(),
                savedGrade.getGradedAt(),
                savedGrade.getPoints(),
                savedGrade.getFeedback(),
                savedGrade.getVersion()
        );

        UUID eventId = UUID.randomUUID();
        GradeChanged gradeChanged = new GradeChanged(
                eventId,
                EventType.GradeChanged,
                1,
                now,
                submission.getId(),
                savedGrade.getVersion(),
                gradeChangePayload
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                eventId,
                KAFKA_TOPIC_NAME,
                submission.getId().toString(),
                objectMapper.writeValueAsString(gradeChanged),
                now
        );

        outboxEventRepository.save(outboxEvent);
        return savedGrade;
    }
}
