package ru.dbocharov.assessment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.Submission;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, UUID> {
    Optional<Submission> findByStudentIdAndAssignment(UUID studentId, Assignment assignment);
}
