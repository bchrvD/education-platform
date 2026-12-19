package ru.dbocharov.identity.exception;

public class UserNotActiveException extends RuntimeException {
    public UserNotActiveException(String msg) {
        super(msg);
    }
}
