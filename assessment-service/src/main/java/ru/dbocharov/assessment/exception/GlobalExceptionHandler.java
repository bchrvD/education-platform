package ru.dbocharov.assessment.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.assessment.dto.ApiError;
import ru.dbocharov.assessment.web.TraceIdFilter;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final static String UNEXPECTED_EXTERNAL_RESPONSE_CODE = "UNEXPECTED_EXTERNAL_RESPONSE";

    @ExceptionHandler(UnexpectedBehaviourExternalService.class)
    public ResponseEntity<ApiError> handleUnexpectedBehaviourExternalService(UnexpectedBehaviourExternalService ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
                UNEXPECTED_EXTERNAL_RESPONSE_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }
}
