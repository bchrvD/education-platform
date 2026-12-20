package ru.dbocharov.course.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.dto.CourseAccessResponse;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.CourseStatus;
import ru.dbocharov.course.entity.Enrollment;
import ru.dbocharov.course.repository.CourseRepository;
import ru.dbocharov.course.repository.EnrollmentRepository;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseAccessResolver {
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseAccessResponse resolveAccess(UUID courseId, UUID userId) {
        Optional<Course> optionalCourse = courseRepository.findById(courseId);
        if (optionalCourse.isEmpty()) return new CourseAccessResponse(false, false, false, false);
        Course course = optionalCourse.get();
        Optional<Enrollment> enrollment = enrollmentRepository.findByStudentIdAndCourseId(userId, courseId);
        return new CourseAccessResponse(
                true,
                CourseStatus.PUBLISHED.equals(course.getStatus()),
                course.getTeacherId().equals(userId),
                enrollment.isPresent()
        );
    }
}
