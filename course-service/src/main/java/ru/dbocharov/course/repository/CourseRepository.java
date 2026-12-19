package ru.dbocharov.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dbocharov.course.entity.Course;

import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID> {
}
