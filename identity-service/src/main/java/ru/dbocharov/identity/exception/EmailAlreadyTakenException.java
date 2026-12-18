package ru.dbocharov.identity.exception;

public class EmailAlreadyTakenException extends RuntimeException {
    public EmailAlreadyTakenException(String msg) {
        super(msg);
    }
}
