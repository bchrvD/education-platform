package ru.dbocharov.course.service;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.dto.CourseResponse;
import ru.dbocharov.course.dto.CreateCourseRequest;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.mapper.CourseMapper;
import ru.dbocharov.course.repository.CourseRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;

    @Transactional
    public CourseResponse createCourse(UUID teacherId, CreateCourseRequest createCourseRequest) {
        Course course = new Course(
                teacherId,
                createCourseRequest.getTitle(),
                createCourseRequest.getDescription().orElse(null),
                Instant.now()
        );
        return courseMapper.map(courseRepository.save(course));
    }
}
