package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ru.dbocharov.assessment.client.courseClient.CourseAccessResponse;
import ru.dbocharov.assessment.client.courseClient.CourseClient;
import ru.dbocharov.assessment.dto.AssignmentResponse;
import ru.dbocharov.assessment.dto.CreateAssignmentRequest;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.exception.NoSuchCourseException;
import ru.dbocharov.assessment.mapper.AssignmentMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final CourseClient courseClient;
    private final AssignmentMapper assignmentMapper;
    private final AssignmentWriter assignmentWriter;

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
        var result = assignmentWriter.save(assignment);
        return assignmentMapper.map(result);
    }
}
