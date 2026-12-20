package ru.dbocharov.course.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.dto.CreateLessonRequest;
import ru.dbocharov.course.dto.LessonResponse;
import ru.dbocharov.course.dto.UpdateLessonRequest;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.CourseStatus;
import ru.dbocharov.course.entity.Enrollment;
import ru.dbocharov.course.entity.Lesson;
import ru.dbocharov.course.exception.*;
import ru.dbocharov.course.mapper.LessonMapper;
import ru.dbocharov.course.repository.CourseRepository;
import ru.dbocharov.course.repository.EnrollmentRepository;
import ru.dbocharov.course.repository.LessonRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonService {
    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final LessonMapper lessonMapper;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional
    public LessonResponse createLesson(UUID courseId, CreateLessonRequest createLessonRequest, UUID teacherId) {
        Course course = courseRepository.findById(courseId).orElseThrow(() -> new NoSuchCourseException("Нет курса с id %s".formatted(courseId)));
        if (!course.getTeacherId().equals(teacherId))
            throw new AccessDeniedException("Пользоватль %s не имеет доступ к курсу %s".formatted(teacherId, courseId));

        List<Lesson> lessons = lessonRepository.findAllByCourse(course);
        for (Lesson lesson : lessons)
            if (lesson.getPosition().equals(createLessonRequest.getPosition()))
                throw new LessonPositionAlreadyTaken("Не удалось создать урок. Позиция %s занята уроком %s".formatted(
                        createLessonRequest.getPosition(), lesson.getId()));

        Lesson newLesson = new Lesson(
                course,
                createLessonRequest.getTitle(),
                createLessonRequest.getContent(),
                createLessonRequest.getPosition()
        );

        return lessonMapper.map(lessonRepository.save(newLesson));
    }

    public List<LessonResponse> getCourseLessons(UUID courseId, UUID id, boolean isTeacher) {
        Course course = courseRepository.findById(courseId).orElseThrow(() -> new NoSuchCourseException("Нет курса с id %s".formatted(courseId)));
        List<Lesson> lessons = lessonRepository.findAllByCourseOrderByPositionAsc(course);
        if (isTeacher) {
            if (!course.getTeacherId().equals(id))
                throw new AccessDeniedException("Преподаватель %s не имеет доступ к курсу %s"
                        .formatted(id, course.getId()));
            return lessons.stream().map(lessonMapper::map).toList();
        } else {
            List<Enrollment> enrollments = enrollmentRepository.findAllByStudentId(id);
            if (!(enrollments.stream().anyMatch(e -> e.getCourse().getId().equals(courseId))
                    && course.getStatus().equals(CourseStatus.PUBLISHED)))
                throw new AccessDeniedException("Пользователь %s не имеет доступ к курсу %s".formatted(id, courseId));
            return lessons.stream().map(lessonMapper::map).toList();
        }
    }

    @Transactional
    public LessonResponse updateLesson(UUID lessonId, UUID teacherId, UpdateLessonRequest updateLessonRequest) {
        Lesson lesson = lessonRepository.findById(lessonId).orElseThrow(() -> new NoSuchLessonException("Урока с id %s не существует".formatted(lessonId)));
        Course course = lesson.getCourse();
        if (!course.getTeacherId().equals(teacherId))
            throw new AccessDeniedException("Преподаватель %s не имеет доступ к курсу %s".formatted(teacherId, course.getId()));

        var positionFromReq = updateLessonRequest.getPosition();
        var contentFromReq = updateLessonRequest.getContent();
        var titleFromReq = updateLessonRequest.getTitle();

        if (positionFromReq == null && contentFromReq == null && titleFromReq == null) {
            throw new NotValidRequestException("Тело запроса не может быть пустым");
        }
            List<Lesson> lessonsByCourse = lessonRepository.findAllByCourse(course);

            if (positionFromReq != null) {
                if (lessonsByCourse.stream().anyMatch(l -> !l.getId().equals(lessonId) && l.getPosition().equals(positionFromReq)))
                    throw new DuplicateLessonPositionException("Не удалось обновить урок %s. Позиция %s уже занята."
                            .formatted(lessonId, updateLessonRequest.getPosition()));
                lesson.setPosition(positionFromReq);
            }
            if (contentFromReq != null) {
                lesson.setContent(contentFromReq);
            }

            if (titleFromReq != null) {
                lesson.setTitle(titleFromReq);
            }
            return lessonMapper.map(lessonRepository.save(lesson));
        }
    }
