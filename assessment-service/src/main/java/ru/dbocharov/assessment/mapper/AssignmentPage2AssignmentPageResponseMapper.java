package ru.dbocharov.assessment.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.dto.AssignmentPageResponse;
import ru.dbocharov.assessment.entity.Assignment;

@Component
@RequiredArgsConstructor
public class AssignmentPage2AssignmentPageResponseMapper implements Mapper<Page<Assignment>, AssignmentPageResponse> {

    private final AssignmentMapper assignmentMapper;
    @Override
    public AssignmentPageResponse map(Page<Assignment> from) {
        return new AssignmentPageResponse(
                from.getContent().stream().map(assignmentMapper::map).toList(),
                from.getNumber(),
                from.getSize(),
                from.getTotalElements(),
                from.getTotalPages()
        );
    }
}
