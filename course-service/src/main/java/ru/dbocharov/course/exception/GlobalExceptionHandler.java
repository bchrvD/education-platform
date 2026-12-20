package ru.dbocharov.course.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.course.dto.ApiError;
import ru.dbocharov.course.web.TraceIdFilter;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final static String ACCESS_DENIED_CODE = "ACCESS_DENIED";
    private final static String NO_SUCH_RESOURCE_CODE = "NO_SUCH_RESOURCE";
    private final static String NOT_VALID_REQUEST_EXCEPTION_CODE = "NOT_VALID_REQUEST_EXCEPTION";
    private final static String LESSON_POSITION_ALREADY_TAKEN_CODE = "LESSON_POSITION_ALREADY_TAKEN";
    private static final String DUPLICATE_LESSON_POSITION_CODE = "DUPLICATE_LESSON_POSITION";
    private static final String COURSE_NOT_PUBLISHED_CODE = "COURSE_NOT_PUBLISHED";

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(
                ACCESS_DENIED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler({
            NoSuchCourseException.class,
            NoSuchLessonException.class
    })
    public ResponseEntity<ApiError> handleNoSuchCourseException(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                NO_SUCH_RESOURCE_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(NotValidRequestException.class)
    public ResponseEntity<ApiError> handleNotValidRequestException(NotValidRequestException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                NOT_VALID_REQUEST_EXCEPTION_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(LessonPositionAlreadyTaken.class)
    public ResponseEntity<ApiError> handleLessonPositionAlreadyTaken(LessonPositionAlreadyTaken ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                LESSON_POSITION_ALREADY_TAKEN_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(DuplicateLessonPositionException.class)
    public ResponseEntity<ApiError> handleLessonPositionAlreadyTaken(DuplicateLessonPositionException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                DUPLICATE_LESSON_POSITION_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(CourseNotPublishedException.class)
    public ResponseEntity<ApiError> handleCourseNotPublishedException(CourseNotPublishedException ex, HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                COURSE_NOT_PUBLISHED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }
}
