package ru.dbocharov.identity.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.identity.dto.ApiError;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final static String INVALID_PASSWORD_CODE = "INVALID_PASSWORD";
    private final static String VALIDATION_ERROR_CODE = "VALIDATION_ERROR";
    private final static String INVALID_REQUEST_BODY_CODE = "INVALID_REQUEST_BODY";
    private final static String EMAIL_ALREADY_TAKEN_CODE = "EMAIL_ALREADY_TAKEN";
    private final static String INVALID_CREDENTIALS_CODE = "INVALID_CREDENTIALS";
    private final static String INVALID_REFRESH_TOKEN_CODE = "INVALID_REFRESH_TOKEN";

    private final static String INCORRECT_REQUEST_BODY_MSG = "Некорректное тело запроса";
    private final static String INVALID_CREDENTIALS_MSG = "Неверный email или пароль";
    private final static String INVALID_REFRESH_TOKEN_MSG = "Refresh-токен недействителен";


    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidPasswordException(InvalidPasswordException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                INVALID_PASSWORD_CODE,
                ex.getMessage(),
                UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                VALIDATION_ERROR_CODE,
                INCORRECT_REQUEST_BODY_MSG,
                UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError>handleHttpMessageNotReadableException(HttpMessageNotReadableException ex){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                INVALID_REQUEST_BODY_CODE,
                INCORRECT_REQUEST_BODY_MSG,
                UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(EmailAlreadyTakenException.class)
    public ResponseEntity<ApiError> handleEmailAlreadyTakenException(EmailAlreadyTakenException ex){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                EMAIL_ALREADY_TAKEN_CODE,
                ex.getMessage(),
                UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentialsException(InvalidCredentialsException ex){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(
                INVALID_CREDENTIALS_CODE,
                INVALID_CREDENTIALS_MSG,
                UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ApiError> handleInvalidRefreshTokenException(InvalidRefreshTokenException ex){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(
                INVALID_REFRESH_TOKEN_CODE,
                INVALID_REFRESH_TOKEN_MSG,
                UUID.randomUUID().toString()
        ));
    }

}
