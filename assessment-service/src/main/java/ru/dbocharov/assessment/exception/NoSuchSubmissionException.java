package ru.dbocharov.assessment.exception;

public class NoSuchSubmissionException extends RuntimeException {
    public NoSuchSubmissionException(String message) {
        super(message);
    }
}
