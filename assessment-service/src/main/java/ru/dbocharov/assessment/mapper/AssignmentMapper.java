package ru.dbocharov.assessment.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.dto.AssignmentResponse;
import ru.dbocharov.assessment.dto.AssignmentStatus;
import ru.dbocharov.assessment.entity.Assignment;

@Component
public class AssignmentMapper implements Mapper<Assignment, AssignmentResponse> {
    @Override
    public AssignmentResponse map(Assignment from) {
        return new AssignmentResponse(
                from.getId(),
                from.getCourseId(),
                from.getTitle(),
                from.getInstructions(),
                from.getMaxPoints(),
                from.getDeadline(),
                AssignmentStatus.valueOf(from.getStatus().name())
        );
    }
}
