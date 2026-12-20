package ru.dbocharov.course.exception;

public class LessonPositionAlreadyTaken extends RuntimeException {
    public LessonPositionAlreadyTaken(String message) {
        super(message);
    }
}
