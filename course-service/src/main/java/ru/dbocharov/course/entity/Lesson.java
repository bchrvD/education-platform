package ru.dbocharov.course.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "lessons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", nullable = false, length = 128)
    @Setter
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "text")
    @Setter
    private String content;

    @Column(name = "position", nullable = false)
    @Setter
    private Integer position;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    public Lesson(Course course, String title, String content, Integer position) {
        this.course = course;
        this.title = title;
        this.content = content;
        this.position = position;
    }
}
