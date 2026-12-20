package ru.dbocharov.course.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.dbocharov.course.entity.Enrollment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findAllByStudentId(UUID studentId);

    Page<Enrollment> findAllByStudentIdOrderByEnrolledAtDesc(UUID studentId, Pageable pageable);

    Page<Enrollment> findAllByStudentId(UUID studentId, Pageable pageable);

    Optional<Enrollment> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    Page<Enrollment> findAllByCourseId(Pageable pageable, UUID courseId);
}
