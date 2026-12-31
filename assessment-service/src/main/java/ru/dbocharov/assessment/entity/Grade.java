package ru.dbocharov.assessment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "grades")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Grade {

    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    @Setter
    private UUID graderId;

    @Column(nullable = false)
    @Setter
    private Integer points;

    @Column(columnDefinition = "text")
    @Setter
    private String feedback;

    @Column(nullable = false)
    @Setter
    private Integer version;

    @Column(nullable = false)
    @Setter
    private Instant gradedAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false, unique = true)
    @Setter
    private Submission submission;

    public Grade(Submission submission, UUID graderId, Integer points, String feedback, Instant gradedAt) {
        this.submission = submission;
        this.graderId = graderId;
        this.points = points;
        this.feedback = feedback;
        this.version = 1;
        this.gradedAt = gradedAt;
    }
}
