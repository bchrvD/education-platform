package ru.dbocharov.course.exception;

public class DuplicateLessonPositionException extends RuntimeException {
    public DuplicateLessonPositionException(String message) {
        super(message);
    }
}
