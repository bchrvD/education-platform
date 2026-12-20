package ru.dbocharov.course.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.LessonResponse;
import ru.dbocharov.course.entity.Lesson;

@Component
public class LessonMapper implements Mapper<Lesson, LessonResponse> {
    @Override
    public LessonResponse map(Lesson from) {
        return new LessonResponse(
                from.getId(),
                from.getCourse().getId(),
                from.getTitle(),
                from.getContent(),
                from.getPosition()
        );
    }
}
