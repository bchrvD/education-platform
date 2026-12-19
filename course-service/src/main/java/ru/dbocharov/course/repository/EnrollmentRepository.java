package ru.dbocharov.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dbocharov.course.entity.Enrollment;

import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
}
