package ru.dbocharov.assessment.exception;

public class DeadlineExpiredException extends RuntimeException {
    public DeadlineExpiredException(String message) {
        super(message);
    }
}
