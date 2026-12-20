package ru.dbocharov.course.exception;

public class CourseNotPublishedException extends RuntimeException {
    public CourseNotPublishedException(String message) {
        super(message);
    }
}
