package ru.dbocharov.assessment.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.assessment.dto.ApiError;
import ru.dbocharov.assessment.web.TraceIdFilter;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final static String UNEXPECTED_EXTERNAL_RESPONSE_CODE = "UNEXPECTED_EXTERNAL_RESPONSE";
    private static final String RESOURCE_NOT_FOUND_CODE = "COURSE_NOT_FOUND";
    private static final String NO_ACCESS_CODE = "NO_ACCESS";
    private static final String NOT_VALID_REQUEST_CODE = "NOT_VALID_REQUEST";
    private static final String COURSE_IS_NOT_PUBLISHED_CODE = "COURSE_IS_NOT_PUBLISHED";

    @ExceptionHandler(UnexpectedBehaviourExternalService.class)
    public ResponseEntity<ApiError> handleUnexpectedBehaviourExternalService(UnexpectedBehaviourExternalService ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
                UNEXPECTED_EXTERNAL_RESPONSE_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }
    @ExceptionHandler({NoSuchCourseException.class, NoSuchAssignmentException.class, NoSuchSubmissionException.class})
    public ResponseEntity<ApiError> handleNoSuchCourseException(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                RESOURCE_NOT_FOUND_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(
                NO_ACCESS_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> handleMethodArgumentNotValidException(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                NOT_VALID_REQUEST_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(CourseIsNotPublishedException.class)
    public ResponseEntity<ApiError> handleCourseIsNotPublishedException(CourseIsNotPublishedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                COURSE_IS_NOT_PUBLISHED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

}
