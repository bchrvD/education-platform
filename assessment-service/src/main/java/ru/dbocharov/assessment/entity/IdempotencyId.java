package ru.dbocharov.assessment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class IdempotencyId implements Serializable {
    @Column(nullable = false)
    private UUID studentId;

    @Column(nullable = false)
    private UUID assignmentId;

    @Column(nullable = false)
    private UUID idempotencyKey;
}
