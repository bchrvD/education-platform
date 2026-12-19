package ru.dbocharov.course.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.CourseResponse;
import ru.dbocharov.course.entity.Course;

import java.time.ZoneOffset;

@Component
public class CourseMapper implements Mapper<Course, CourseResponse> {
    @Override
    public CourseResponse map(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getTeacherId(),
                course.getTitle(),
                course.getDescription(),
                CourseResponse.StatusEnum.valueOf(course.getStatus().name()),
                course.getCreatedAt().atOffset(ZoneOffset.UTC)
        );
    }
}
