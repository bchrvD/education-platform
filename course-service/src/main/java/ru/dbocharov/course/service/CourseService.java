package ru.dbocharov.course.service;


import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.cache.CourseCache;
import ru.dbocharov.course.cache.CourseCacheInvalidation;
import ru.dbocharov.course.dto.CoursePageResponse;
import ru.dbocharov.course.dto.CourseResponse;
import ru.dbocharov.course.dto.CreateCourseRequest;
import ru.dbocharov.course.dto.UpdateCourseRequest;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.CourseStatus;
import ru.dbocharov.course.entity.Enrollment;
import ru.dbocharov.course.exception.NoSuchCourseException;
import ru.dbocharov.course.exception.NotValidRequestException;
import ru.dbocharov.course.mapper.CourseMapper;
import ru.dbocharov.course.mapper.CoursePage2PageResponseMapper;
import ru.dbocharov.course.repository.CourseRepository;
import ru.dbocharov.course.repository.EnrollmentRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseMapper courseMapper;
    private final CoursePage2PageResponseMapper coursePageResponseMapper;
    private final CourseCache courseCache;
    private final ApplicationEventPublisher eventPublisher;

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

    public CourseResponse getCourseById(UUID id, UUID requesterId, boolean isTeacher) {
        var cached = courseCache.getCard(id);
        if (cached.isPresent()) return cached.get();

        Course course = courseRepository.findById(id).orElseThrow(() ->
                new NoSuchCourseException("Курс с id %s отсутсвует".formatted(id.toString())));
        if (CourseStatus.PUBLISHED.equals(course.getStatus())) {
            CourseResponse response = courseMapper.map(course);
            courseCache.putCard(response);
            return response;
        } else if (course.getTeacherId().equals(requesterId) && isTeacher) return courseMapper.map(course);
        else throw new AccessDeniedException("Пользователь %s не имеет доступ к курсе %s".formatted(requesterId, id));
    }

    public CoursePageResponse getPublishedCourses(Integer page, Integer size) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        var cached = courseCache.getPage(page, size);
        if (cached.isPresent()) return cached.get();

        Page<Course> publishedCourses = courseRepository.findAllByStatus(CourseStatus.PUBLISHED, pageable);
        CoursePageResponse response = coursePageResponseMapper.map(publishedCourses);
        courseCache.putPage(response);
        return response;
    }

    @Transactional
    public CourseResponse publishCourse(UUID id, UUID teacherId) {
        Course course = courseRepository.findById(id).orElseThrow(() ->
                new NoSuchCourseException("Курс с id %s отсутсвует".formatted(id.toString())));
        if (!course.getTeacherId().equals(teacherId))
            throw new AccessDeniedException("Этот курс не принадлежит данному учителю");
        course.setStatus(CourseStatus.PUBLISHED);
        eventPublisher.publishEvent(new CourseCacheInvalidation(id));
        return courseMapper.map(courseRepository.save(course));
    }

    @Transactional
    public CourseResponse updateCourseById(UUID id, UUID teacherId, UpdateCourseRequest updateCourseRequest) {
        validateUpdateCourseRequest(updateCourseRequest);
        Course course = courseRepository.findById(id).orElseThrow(() ->
                new NoSuchCourseException("Курс с id %s отсутсвует".formatted(id.toString())));
        if (!course.getTeacherId().equals(teacherId))
            throw new AccessDeniedException("Этот курс вам не принадлежит данному учителю");
        if (updateCourseRequest.getTitle() != null) course.setTitle(updateCourseRequest.getTitle());
        if (updateCourseRequest.getDescription().isPresent())
            course.setDescription(updateCourseRequest.getDescription().get());
        eventPublisher.publishEvent(new CourseCacheInvalidation(id));
        return courseMapper.map(courseRepository.save(course));
    }

    private void validateUpdateCourseRequest(UpdateCourseRequest request) {
        boolean hasTitle = request.getTitle() != null;
        boolean hasDescription = request.getDescription().isPresent();

        if (!hasTitle && !hasDescription) {
            throw new NotValidRequestException(
                    "Тело запроса не может быть пустым"
            );
        }

        if (hasTitle && request.getTitle().isBlank()) {
            throw new NotValidRequestException(
                    "Название курса не может быть пустым"
            );
        }
    }

    public CoursePageResponse getMyCourses(UUID studentId, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("course.createdAt"),
                        Sort.Order.desc("course.id")
                )
        );
        Page<Enrollment> enrollmentPage = enrollmentRepository.findAllByStudentId(studentId, pageable);
        Page<Course> coursesPage = enrollmentPage.map(Enrollment::getCourse);
        return coursePageResponseMapper.map(coursesPage);
    }

    public CoursePageResponse getMyTeachingCourses(UUID teacherId, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(
                page, size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
        Page<Course> courses = courseRepository.findAllByTeacherId(teacherId, pageable);
        return coursePageResponseMapper.map(courses);
    }
}
