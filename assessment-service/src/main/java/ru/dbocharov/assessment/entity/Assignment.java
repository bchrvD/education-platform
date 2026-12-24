package ru.dbocharov.assessment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "assignments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column
    private UUID id;

    @Column(nullable = false)
    private UUID courseId;

    @Column(nullable = false, length = 128)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String instructions;

    @Column(nullable = false)
    private Integer maxPoints;

    @Column(nullable = false)
    private Instant deadline;

    @Column(nullable = false, length = 16)
    @Enumerated(EnumType.STRING)
    @Setter
    private AssignmentStatus status;

    public Assignment(UUID courseId, String title, String instructions, Integer maxPoints, Instant deadline) {
        this.courseId = courseId;
        this.title = title;
        this.instructions = instructions;
        this.maxPoints = maxPoints;
        this.deadline = deadline;
        this.status = AssignmentStatus.DRAFT;
    }

}
