package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.dto.SubmissionPageResponse;
import ru.dbocharov.assessment.dto.SubmissionResponse;
import ru.dbocharov.assessment.dto.SubmitAssignmentRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.entity.Grade;
import ru.dbocharov.assessment.entity.Submission;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.mapper.GradeMapper;
import ru.dbocharov.assessment.mapper.SubmissionMapper;
import ru.dbocharov.assessment.mapper.SubmissionPage2SubmissionPageResponseMapper;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubmissionService {
    private final CourseClient courseClient;
    private final AssignmentActions assignmentActions;
    private final SubmissionActions submissionActions;
    private final GradeActions gradeActions;
    private final SubmissionMapper submissionMapper;
    private final SubmissionPage2SubmissionPageResponseMapper submissionPageMapper;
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

    public SubmissionPageResponse getListAssignmentSubmissions(UUID userId, UUID assignmentId, Integer page, Integer size) {
        UUID courseId = assignmentActions.getCourseIdByAssignmentId(assignmentId);
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Не найден курс");
        if (!response.isOwner()) throw new AccessDeniedException("Преподаватель %s не владеет курсом %s".formatted(userId, courseId));

        Assignment assignment = assignmentActions.findById(assignmentId);
        Page<Submission> submissionPage = submissionActions.findSubmissionsByAssignmentId(assignment, page, size);
        Map<UUID, GradeResponse> gradeResponsesByASubmissionIds= gradeActions.findGradesGropedBySubmissionIds(
                submissionPage.getContent().stream().map(submission -> submission.getId()
                ).toList())
                .values().stream().map(gradeMapper::map).collect(Collectors.toMap(
                        GradeResponse::getSubmissionId,
                        gradeResponse -> gradeResponse
                ));
        return submissionPageMapper.map(submissionPage, gradeResponsesByASubmissionIds);
    }

    public SubmissionResponse submitAssignment(UUID userId, UUID assignmentId, UUID idempotencyKey, SubmitAssignmentRequest submitAssignmentRequest) {
        UUID courseId = assignmentActions.getCourseIdByAssignmentId(assignmentId);
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Не найден курс");
        if (!response.published() || !response.enrolled()) throw new AccessDeniedException("Студент %s не имеет доступа к курсу %s".formatted(userId, courseId));

        Submission result = submissionActions.submitAssignment(userId, assignmentId, idempotencyKey, submitAssignmentRequest.getAnswer());

        return submissionMapper.map(result, null);
    }
}
