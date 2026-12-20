package ru.dbocharov.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.Lesson;

import java.util.List;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {
    List<Lesson> findAllByCourseOrderByPositionAsc(Course course);
    List<Lesson> findAllByCourse(Course course);
}
