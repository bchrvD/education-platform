package ru.dbocharov.assessment.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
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
    private static final String RESOURCE_IS_NOT_PUBLISHED_CODE = "RESOURCE_IS_NOT_PUBLISHED";
    private static final String DEADLINE_EXPIRED_CODE = "DEADLINE_EXPIRED";
    private static final String IDEMPOTENCY_KEY_CONFLICT_CODE = "IDEMPOTENCY_KEY_CONFLICT";
    private static final String SUBMISSION_ALREADY_EXISTS_CODE = "SUBMISSION_ALREADY_EXISTS";
    private static final String NOT_VALID_GRADE_VERSION_CODE = "NOT_VALID_GRADE_VERSION";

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

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            ConstraintViolationException.class, NotValidRequestException.class})
    public ResponseEntity<ApiError> handleMethodArgumentNotValidException(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                NOT_VALID_REQUEST_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler({CourseIsNotPublishedException.class, AssignmentIsNotPublishedException.class})
    public ResponseEntity<ApiError> handleCourseIsNotPublishedException(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                RESOURCE_IS_NOT_PUBLISHED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(DeadlineExpiredException.class)
    public ResponseEntity<ApiError> handleSubmissionDeadlineExpiredException(DeadlineExpiredException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                DEADLINE_EXPIRED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(IdempotencyKeyConflictException.class)
    public ResponseEntity<ApiError> handleIdempotencyKeyConflictException(IdempotencyKeyConflictException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                IDEMPOTENCY_KEY_CONFLICT_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(SubmissionAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleSubmissionAlreadyExistsException(SubmissionAlreadyExistsException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                SUBMISSION_ALREADY_EXISTS_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(NotExpectedGradeVersionException.class)
    public ResponseEntity<ApiError> handleNotExpectedGradeVersionException(NotExpectedGradeVersionException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                NOT_VALID_GRADE_VERSION_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }
}
