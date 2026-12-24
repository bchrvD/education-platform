package ru.dbocharov.assessment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    Page<Assignment> findAssignmentsByCourseIdAndStatus(UUID courseId, AssignmentStatus status, Pageable pageable);

    Page<Assignment> findAssignmentsByCourseId(UUID courseId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assignment a where a.id = :id")
    Optional<Assignment> findForUpdateById(UUID id);
}
