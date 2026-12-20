package ru.dbocharov.course.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "courses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "teacher_id", nullable = false)
    private UUID teacherId;

    @Column(name = "title", nullable = false, length = 128)
    @Setter
    private String title;

    @Column(name = "description", columnDefinition = "text")
    @Setter
    private String description;

    @Column(name = "status", nullable = false, length = 16)
    @Enumerated(EnumType.STRING)
    @Setter
    private CourseStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Course(UUID teacherId, String title, String description, Instant createdAt) {
        this.teacherId = teacherId;
        this.title = title;
        this.description = description;
        this.status = CourseStatus.DRAFT;
        this.createdAt = createdAt;
    }

}
