package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.SubmissionResponse;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.mapper.GradeMapper;
import ru.dbocharov.assessment.mapper.SubmissionMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubmissionService {
    private final CourseClient courseClient;
    private final AssignmentActions assignmentActions;
    private final SubmissionActions submissionActions;
    private final GradeActions gradeActions;
    private final SubmissionMapper submissionMapper;
    private final GradeMapper gradeMapper;

    public SubmissionResponse getSubmission(UUID userId, UUID assignmentId) {
        UUID courseId = assignmentActions.getCourseIdByAssignmentId(assignmentId);
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Не найден курс");
        if (!response.published() || !response.enrolled()) throw new AccessDeniedException("Студент %s не имеет доступа к курсу %s".formatted(userId, courseId));
        Assignment assignment = assignmentActions.findById(assignmentId);
        if (!assignment.getStatus().equals(AssignmentStatus.PUBLISHED)) throw new AccessDeniedException("Студент %s не имеет доступа к заданию %s".formatted(userId, assignment.getId()));
        Submission submission = submissionActions.findSubmissionByStudentIdAndAssignment(userId, assignment);
        Grade grade = gradeActions.findGradeBySubmissionId(submission.getId());
        return submissionMapper.map(submission, gradeMapper.map(grade));
    }
}
