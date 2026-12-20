package ru.dbocharov.course.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.EnrollmentPageResponse;
import ru.dbocharov.course.entity.Enrollment;

@Component
@RequiredArgsConstructor
public class EnrollmentPage2EnrollmentPageResponseMapper implements Mapper<Page<Enrollment>, EnrollmentPageResponse> {

    private final EnrollmentMapper enrollmentMapper;
    @Override
    public EnrollmentPageResponse map(Page<Enrollment> from) {
        return new EnrollmentPageResponse(
                from.getContent().stream().map(enrollmentMapper::map).toList(),
                from.getNumber(),
                from.getSize(),
                from.getTotalElements(),
                from.getTotalPages()
        );
    }
}
