package ru.dbocharov.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dbocharov.course.entity.Lesson;

import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {
}
