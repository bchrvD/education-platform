package ru.dbocharov.course.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.dbocharov.course.entity.Course;
import ru.dbocharov.course.entity.CourseStatus;

import java.util.UUID;

@Repository
public interface CourseRepository extends JpaRepository<Course, UUID> {

    Page<Course> findAllByStatus(CourseStatus status, Pageable pageable);

    Page<Course> findAllByTeacherId(UUID teacherId, Pageable pageable);
}
