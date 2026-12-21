package ru.dbocharov.assessment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.dbocharov.assessment.entity.Idempotency;
import ru.dbocharov.assessment.entity.IdempotencyId;

@Repository
public interface IdempotencyRepository extends JpaRepository<Idempotency, IdempotencyId> {
}
