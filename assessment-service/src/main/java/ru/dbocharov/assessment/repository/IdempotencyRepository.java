package ru.dbocharov.assessment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.dbocharov.assessment.entity.Idempotency;
import ru.dbocharov.assessment.entity.IdempotencyId;

import java.util.Optional;

@Repository
public interface IdempotencyRepository extends JpaRepository<Idempotency, IdempotencyId> {
    Optional<Idempotency> findById(IdempotencyId id);
}
