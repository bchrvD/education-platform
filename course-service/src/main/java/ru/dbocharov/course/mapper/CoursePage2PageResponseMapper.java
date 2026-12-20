package ru.dbocharov.course.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.CoursePageResponse;
import ru.dbocharov.course.entity.Course;

@Component
@RequiredArgsConstructor
public class CoursePage2PageResponseMapper implements Mapper<Page<Course>, CoursePageResponse> {

    private final CourseMapper courseMapper;

    @Override
    public CoursePageResponse map(Page<Course> courses) {
        return new CoursePageResponse(
                courses.getContent().stream().map(courseMapper::map).toList(),
                courses.getNumber(),
                courses.getSize(),
                courses.getTotalElements(),
                courses.getTotalPages()
        );
    }
}
