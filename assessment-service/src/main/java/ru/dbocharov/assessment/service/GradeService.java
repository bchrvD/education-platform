package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.dto.GradeSubmissionRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.exception.CourseIsNotPublishedException;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.exception.NotExpectedGradeVersionException;
import ru.dbocharov.assessment.exception.NotValidRequestException;
import ru.dbocharov.assessment.mapper.GradeMapper;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradeService {
    private final GradeActions gradeActions;
    private final SubmissionActions submissionActions;
    private final GradeMapper gradeMapper;
    private final CourseClient courseClient;

    public ResponseEntity<GradeResponse> gradeSubmission(UUID userId, UUID submissionId, GradeSubmissionRequest gradeSubmissionRequest) {
        Submission submission = submissionActions.getSubmissionById(submissionId);
        Assignment assignment = submission.getAssignment();

        UUID courseId = assignment.getCourseId();
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Курс %s не существует".formatted(courseId));
        if (!response.isOwner())
            throw new AccessDeniedException("Пользователь %s не является владельцем курса %s".formatted(userId, courseId));
        if (!response.published()) throw new CourseIsNotPublishedException("Курс %s не опубликован".formatted(courseId));

        Integer points = gradeSubmissionRequest.getPoints();
        if (points==null || points < 0 || points>assignment.getMaxPoints()) throw new NotValidRequestException("Невалидное значение points в запросе.");

        Grade grade = gradeActions.findGradeBySubmissionId(submissionId);
        if (grade == null) {
            if (!gradeSubmissionRequest.getExpectedVersion().equals(0))
                throw new NotExpectedGradeVersionException("Ожидаемая и фактическая версия оценок не совпадают");

            Grade newGrade = new Grade(submission, userId, gradeSubmissionRequest.getPoints(), gradeSubmissionRequest.getFeedback(), Instant.now());
            Grade savedGrade = gradeActions.saveGradeAndPublishGradeChangeEvent(newGrade);
            return ResponseEntity.status(HttpStatus.CREATED).body(gradeMapper.map(savedGrade));
        }
        else {
            Integer currentVersion = grade.getVersion();
            if (!currentVersion.equals(gradeSubmissionRequest.getExpectedVersion()))
                throw new NotExpectedGradeVersionException("Ожидаемая и фактическая версия оценок не совпадают");
            currentVersion++;
            grade.setVersion(currentVersion);
            grade.setPoints(gradeSubmissionRequest.getPoints());
            grade.setFeedback(gradeSubmissionRequest.getFeedback());
            grade.setGradedAt(Instant.now());
            grade.setGraderId(userId);
            Grade savedGrade = gradeActions.saveGradeAndPublishGradeChangeEvent(grade);
            return ResponseEntity.ok(gradeMapper.map(savedGrade));
        }

    }
}
