package ru.dbocharov.course.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.dto.EnrollmentPageResponse;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.CourseStatus;
import ru.dbocharov.course.entity.Enrollment;
import ru.dbocharov.course.exception.CourseNotPublishedException;
import ru.dbocharov.course.exception.NoSuchCourseException;
import ru.dbocharov.course.mapper.EnrollmentMapper;
import ru.dbocharov.course.mapper.EnrollmentPage2EnrollmentPageResponseMapper;
import ru.dbocharov.course.outbox.EnrollmentOutboxWriter;
import ru.dbocharov.course.repository.CourseRepository;
import ru.dbocharov.course.repository.EnrollmentRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentMapper enrollmentMapper;
    private final EnrollmentPage2EnrollmentPageResponseMapper enrollmentPageResponseMapper;
    private final EnrollmentOutboxWriter outboxWriter;

    @Transactional
    public EnrollmentResult enrollInCourse(UUID userId, UUID courseId) {
        Course course = courseRepository.findById(courseId).orElseThrow(() ->
                new NoSuchCourseException("Курс %s не существует".formatted(courseId)));
        if (!course.getStatus().equals(CourseStatus.PUBLISHED))
            throw new CourseNotPublishedException("Курс %s имеет статус, отличный от PUBLISHED".formatted(courseId));

        Optional<Enrollment> optionalEnrollment = enrollmentRepository.findByStudentIdAndCourseId(userId, courseId);
        if (optionalEnrollment.isPresent()) return new EnrollmentResult(enrollmentMapper.map(optionalEnrollment.get()), false);
        else {
            Enrollment enrollment = new Enrollment(
                    course,
                    userId,
                    Instant.now()
            );
            Enrollment saved = enrollmentRepository.save(enrollment);
            outboxWriter.saveEnrollmentCreated(saved);
            return new EnrollmentResult(enrollmentMapper.map(saved), true);
        }
    }

    public EnrollmentPageResponse getListCourseEnrollments(UUID userId, UUID courseId, Integer page, Integer size) {
        Course course = courseRepository.findById(courseId).orElseThrow(() -> new NoSuchCourseException("Курс %s не существует".formatted(courseId)));
        if (!course.getTeacherId().equals(userId))
            throw new AccessDeniedException("Преподаватель %s не имеет доступ к курсу %s".formatted(userId, courseId));
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("enrolledAt"),
                        Sort.Order.desc("id")
                )
        );
        return enrollmentPageResponseMapper.map(enrollmentRepository.findAllByCourseId(pageable, courseId));
    }
}
