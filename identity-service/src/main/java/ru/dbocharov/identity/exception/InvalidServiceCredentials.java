package ru.dbocharov.identity.exception;

public class InvalidServiceCredentials extends RuntimeException {
    public InvalidServiceCredentials(String message) {
        super(message);
    }
}
