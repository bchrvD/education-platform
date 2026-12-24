package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.AssignmentPageResponse;
import ru.dbocharov.assessment.dto.AssignmentResponse;
import ru.dbocharov.assessment.dto.CreateAssignmentRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.exception.CourseIsNotPublishedException;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.mapper.AssignmentMapper;
import ru.dbocharov.assessment.mapper.AssignmentPage2AssignmentPageResponseMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final CourseClient courseClient;
    private final AssignmentMapper assignmentMapper;
    private final AssignmentActions assignmentActions;
    private final AssignmentPage2AssignmentPageResponseMapper assignmentPageResponseMapper;

    public AssignmentResponse createAssignment(UUID userId, UUID courseId, CreateAssignmentRequest createAssignmentRequest) {
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Курс %s не существует".formatted(courseId));
        if (!response.isOwner())
            throw new AccessDeniedException("Пользователь %s не является владельцем курса %s".formatted(userId, courseId));
        Assignment assignment = new Assignment(courseId,
                createAssignmentRequest.getTitle(),
                createAssignmentRequest.getInstructions(),
                createAssignmentRequest.getMaxPoints(),
                createAssignmentRequest.getDeadline()
        );
        var result = assignmentActions.save(assignment);
        return assignmentMapper.map(result);
    }

    public AssignmentPageResponse getAssignmentsByCourse(UUID userId, UUID courseId, Integer page, Integer size) {
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Курс %s не существует".formatted(courseId));
        Page<Assignment> assignmentPage;
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("id")
                )
        );
        if (response.isOwner()) assignmentPage = getPublishAndDraftAssignmentsByCourse(courseId, pageable);
        else if (!response.published() || !response.enrolled())
            throw new AccessDeniedException("Пользователь %s не имеет доступ к курсу %s".formatted(userId, courseId));
        else assignmentPage = getPublishAssignmentsByCourse(courseId, pageable);
        return assignmentPageResponseMapper.map(assignmentPage);
    }

    public AssignmentResponse publishAssignment(UUID userId, UUID assignmentId) {
        UUID courseId = assignmentActions.getCourseIdByAssignmentId(assignmentId);
        CourseAccessResponse response = courseClient.getAccess(courseId, userId);
        if (!response.exists()) throw new NoSuchCourseException("Курс %s не существует".formatted(courseId));
        if (!response.isOwner()) throw new AccessDeniedException("Пользователь %s не владеет курсом %s".formatted(userId, courseId));
        if (!response.published()) throw new CourseIsNotPublishedException("Курс %s не опубликован".formatted(courseId));
        else return assignmentMapper.map(assignmentActions.publishAssignment(assignmentId));
    }

    private Page<Assignment> getPublishAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentActions.getPublishAssignmentsByCourse(courseId, pageable);
    }

    private Page<Assignment> getPublishAndDraftAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentActions.getPublishAndDraftAssignmentsByCourse(courseId, pageable);
    }
}
