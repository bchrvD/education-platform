package ru.dbocharov.assessment.exception;

public class NotExpectedGradeVersionException extends RuntimeException {
    public NotExpectedGradeVersionException(String message) {
        super(message);
    }
}
