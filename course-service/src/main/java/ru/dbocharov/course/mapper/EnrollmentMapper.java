package ru.dbocharov.course.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.EnrollmentResponse;
import ru.dbocharov.course.entity.Enrollment;

import java.time.ZoneOffset;

@Component
public class EnrollmentMapper implements Mapper<Enrollment, EnrollmentResponse> {
    @Override
    public EnrollmentResponse map(Enrollment from) {
        return new EnrollmentResponse(
                from.getId(),
                from.getCourse().getId(),
                from.getStudentId(),
                from.getEnrolledAt().atOffset(ZoneOffset.UTC)
        );
    }
}
