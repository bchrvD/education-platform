package ru.dbocharov.assessment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;


@Entity
@Table(name = "idempotencies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Idempotency {
    @EmbeddedId
    private IdempotencyId id;

    @Column(nullable = false, length = 64)
    private String requestHash;

    @Column(nullable = false)
    private Short responseStatus;

    @Column(nullable = false, columnDefinition = "text")
    private String responseBody;

    @Column(nullable = false)
    private Instant createdAt;



    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    @Setter
    private Submission submission;

    public Idempotency(IdempotencyId id, String requestHash, Submission submission,
                       Short responseStatus, String responseBody, Instant createdAt) {
        this.id = id;
        this.requestHash = requestHash;
        this.submission = submission;
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
        this.createdAt = createdAt;
    }

}
