package ru.dbocharov.assessment.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.dto.GradeResponse;
import ru.dbocharov.assessment.dto.SubmissionPageResponse;
import ru.dbocharov.assessment.entity.Submission;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SubmissionPage2SubmissionPageResponseMapper {

    private final SubmissionMapper submissionMapper;

    public SubmissionPageResponse map(Page<Submission> from, Map<UUID, GradeResponse> gradeResponsesBySubmissionIds) {
        return new SubmissionPageResponse(
                from.getContent().stream().map(s->submissionMapper.map(s, gradeResponsesBySubmissionIds.get(s.getId()))).toList(),
                from.getNumber(),
                from.getSize(),
                from.getTotalElements(),
                from.getTotalPages()
        );
    }
}
