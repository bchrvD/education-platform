package ru.dbocharov.identity.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.identity.dto.ApiError;
import ru.dbocharov.identity.web.TraceIdFilter;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final static String INVALID_PASSWORD_CODE = "INVALID_PASSWORD";
    private final static String VALIDATION_ERROR_CODE = "VALIDATION_ERROR";
    private final static String INVALID_REQUEST_BODY_CODE = "INVALID_REQUEST_BODY";
    private final static String EMAIL_ALREADY_TAKEN_CODE = "EMAIL_ALREADY_TAKEN";
    private final static String INVALID_CREDENTIALS_CODE = "INVALID_CREDENTIALS";
    private final static String INVALID_REFRESH_TOKEN_CODE = "INVALID_REFRESH_TOKEN";
    private final static String ENTITY_NOT_FOUND_CODE = "ENTITY_NOT_FOUND";
    private final static String USER_NOT_ACTIVE_CODE = "USER_NOT_ACTIVE";
    private static final String INVALID_SERVICE_CREDENTIALS_CODE = "INVALID_SERVICE_CREDENTIALS";

    private final static String INCORRECT_REQUEST_BODY_MSG = "Некорректное тело запроса";
    private final static String INVALID_CREDENTIALS_MSG = "Неверный email или пароль";
    private final static String INVALID_REFRESH_TOKEN_MSG = "Refresh-токен недействителен";


    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidPasswordException(InvalidPasswordException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                INVALID_PASSWORD_CODE,
                ex.getMessage(),
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                VALIDATION_ERROR_CODE,
                INCORRECT_REQUEST_BODY_MSG,
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError>handleHttpMessageNotReadableException(HttpMessageNotReadableException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                INVALID_REQUEST_BODY_CODE,
                INCORRECT_REQUEST_BODY_MSG,
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(EmailAlreadyTakenException.class)
    public ResponseEntity<ApiError> handleEmailAlreadyTakenException(EmailAlreadyTakenException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                EMAIL_ALREADY_TAKEN_CODE,
                ex.getMessage(),
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentialsException(InvalidCredentialsException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(
                INVALID_CREDENTIALS_CODE,
                INVALID_CREDENTIALS_MSG,
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ApiError> handleInvalidRefreshTokenException(InvalidRefreshTokenException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(
                INVALID_REFRESH_TOKEN_CODE,
                INVALID_REFRESH_TOKEN_MSG,
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiError> handleEntityNotFoundException(EntityNotFoundException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                ENTITY_NOT_FOUND_CODE,
                ex.getMessage(),
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(UserNotActiveException.class)
    public ResponseEntity<ApiError> handleUserNotActiveException(UserNotActiveException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(
                USER_NOT_ACTIVE_CODE,
                ex.getMessage(),
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }

    @ExceptionHandler(InvalidServiceCredentials.class)
    public ResponseEntity<ApiError> handleInvalidServiceCredentials(InvalidServiceCredentials ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(
                INVALID_SERVICE_CREDENTIALS_CODE,
                ex.getMessage(),
                (String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME)
        ));
    }
}
