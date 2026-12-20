package ru.dbocharov.course.exception;

public class NoSuchLessonException extends RuntimeException {
    public NoSuchLessonException(String message) {
        super(message);
    }
}
