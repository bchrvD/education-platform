package ru.dbocharov.assessment.exception;

public class AssignmentIsNotPublishedException extends RuntimeException {
    public AssignmentIsNotPublishedException(String message) {
        super(message);
    }
}
