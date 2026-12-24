package ru.dbocharov.assessment.exception;

public class CourseIsNotPublishedException extends RuntimeException {
    public CourseIsNotPublishedException(String message) {
        super(message);
    }
}
