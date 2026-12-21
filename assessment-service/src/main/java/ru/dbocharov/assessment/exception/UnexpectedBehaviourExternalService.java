package ru.dbocharov.assessment.exception;

public class UnexpectedBehaviourExternalService extends RuntimeException {
    public UnexpectedBehaviourExternalService(String message) {
        super(message);
    }
    public UnexpectedBehaviourExternalService(String message, Throwable cause) {
        super(message, cause);
    }
}
