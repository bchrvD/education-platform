package ru.dbocharov.assessment.exception;

public class SubmissionAlreadyExistsException extends RuntimeException {
    public SubmissionAlreadyExistsException(String message) {
        super(message);
    }
}
