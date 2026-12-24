package ru.dbocharov.assessment.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.entity.Grade;

@Component
public class GradeMapper implements Mapper<Grade, GradeResponse> {
    @Override
    public GradeResponse map(Grade from) {
        if (from == null) return null;
        return new GradeResponse(
                from.getId(),
                from.getSubmission().getId(),
                from.getGraderId(),
                from.getPoints(),
                from.getFeedback(),
                from.getVersion(),
                from.getGradedAt()
        );
    }
}
